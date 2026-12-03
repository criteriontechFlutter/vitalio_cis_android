"""Builds the Vitalio staging Postman collection (v2.1) + environment for load testing.

Order follows a patient's session in the app: login -> home -> each feature.
Writes are skipped unless includeWrites=true; booking / email / video-call need their own flags.
"""
import json, sys, uuid
from pathlib import Path

OUT = Path(sys.argv[1])
OUT.mkdir(parents=True, exist_ok=True)

M82, M84, M96 = "{{baseUrl}}:4082", "{{baseUrl}}:4084", "{{baseUrl}}:4096"
M119 = "{{baseUrl}}:4119"


def js(src):
    return [l for l in src.strip("\n").split("\n")]


def req(name, method, base, path, query=None, body=None, tests=None, pre=None, desc=None, headers=None):
    q = [{"key": k, "value": str(v)} for k, v in (query or {}).items()]
    raw = f"{base}/{path}" + ("?" + "&".join(f"{x['key']}={x['value']}" for x in q) if q else "")
    r = {
        "method": method,
        "header": [{"key": "Content-Type", "value": "application/json"}] + [{"key": k, "value": v} for k, v in (headers or {}).items()],
        "url": {"raw": raw, "host": [base], "path": path.split("/"), "query": q},
    }
    if body is not None:
        r["body"] = {"mode": "raw", "raw": json.dumps(body, indent=2), "options": {"raw": {"language": "json"}}}
    if desc:
        r["description"] = desc
    ev = []
    if pre:
        ev.append({"listen": "prerequest", "script": {"type": "text/javascript", "exec": js(pre)}})
    if tests:
        ev.append({"listen": "test", "script": {"type": "text/javascript", "exec": js(tests)}})
    item = {"name": name, "request": r}
    if ev:
        item["event"] = ev
    return item


def folder(name, items, desc=None):
    f = {"name": name, "item": items}
    if desc:
        f["description"] = desc
    return f


# Finds an item anywhere in responseValue (list, or object holding lists) that matches fn.
FIND = """
function findItem(fn) {
  let rv; try { rv = pm.response.json().responseValue; } catch (e) { return null; }
  const pool = [];
  (function walk(v) { if (Array.isArray(v)) v.forEach(x => { pool.push(x); walk(x); }); else if (v && typeof v === 'object') Object.values(v).forEach(walk); })(rv);
  const hits = pool.filter(x => x && typeof x === 'object' && fn(x));
  return hits.length ? hits[hits.length - 1] : null;
}
"""

# ---------------------------------------------------------------- 01 Login
login = folder("01 · Login", [
    req("Send login OTP", "POST", M82, "api/LogInForVitalioApp/SendLoginOtp",
        query={"key": "{{mobileNo}}", "ifLoggedOutFromAllDevices": "true"},
        tests="""
const rv = (pm.response.json() || {}).responseValue || {};
if (rv.uhid) pm.environment.set('uhid', rv.uhid);
if (rv.clientId) pm.environment.set('clientId', rv.clientId);
if (rv.otp) pm.environment.set('otp', String(rv.otp));
pm.test('OTP sent for a registered number', () => pm.expect(rv.isRegisterd).to.eql(1));
""", desc="Sends an SMS. Skipped unless doLogin=true."),
    req("Verify OTP", "GET", M82, "api/LogInForVitalioApp/VerifyOTP",
        query={"key": "{{uhid}}", "otp": "{{otp}}", "deviceToken": "{{deviceToken}}", "ifLoggedOutFromAllDevices": "true"},
        tests="""
const j = pm.response.json() || {};
pm.test('Login accepted', () => pm.expect(j.status).to.eql(1));
const p = j.responseValue || {};
if (p.pid) pm.environment.set('pid', p.pid);
if (p.uhId) pm.environment.set('uhid', p.uhId);
if (p.clientId) pm.environment.set('clientId', p.clientId);
""", desc="ifLoggedOutFromAllDevices=true signs this patient out of every phone, as the app does."),
    req("Patient details by mobile", "GET", M82, "api/PatientRegistration/GetPatientDetailsByMobileNo",
        query={"mobileNo": "{{mobileNo}}", "uhid": "{{uhid}}", "ClientId": "{{clientId}}"}),
], "Runs only when doLogin=true. For load runs keep it off and pre-fill uhid / pid / clientId.")

# ---------------------------------------------------------------- 02 Home
home = folder("02 · Home dashboard", [
    req("Patient dashboard", "GET", M82, "api/PatientDashboard/GetPatientDashboardData",
        query={"UHID": "{{uhid}}", "clientId": "{{clientId}}"}),
    req("Last vitals", "GET", M82, "api/PatientVital/FetchLastVital",
        query={"uhid": "{{uhid}}", "ClientId": "{{clientId}}", "userId": "{{pid}}"}),
    req("Today's medicines", "GET", M82, "api/PatientMedicineIntake/FetchPatientMedicineIntake",
        query={"pid": "{{pid}}", "givenDate": "{{today}}", "clientId": "{{clientId}}"}),
    req("Daily diet overview", "GET", M96, "api/DietPlan/GetDailyDietOverview",
        query={"pid": "{{pid}}", "clientId": "{{clientId}}"}),
    req("Upcoming appointments", "GET", M82, "api/PatientRegistration/FetchUpcomingAppointmentList",
        query={"pid": "{{pid}}", "ClientId": "{{clientId}}"}),
])

# ---------------------------------------------------------------- 03 Vitals
vital_body = {k: "" for k in ["vmValueBPSys", "vmValueBPDias", "vmValueSPO2", "vmValueRespiratoryRate",
                              "vmValueHeartRate", "vmValuePulse", "vmValueRbs", "vmValueTemperature", "weight", "height"]}
vital_body.update({"vmValuePulse": "{{$randomInt}}", "vmValueSPO2": "98", "uhid": "{{uhid}}", "userId": "{{pid}}",
                   "vitalDate": "{{today}}", "vitalTime": "{{nowTime}}", "clientId": "{{clientId}}",
                   "isFromPatient": "true", "isFromMachine": "0", "positionId": "0"})
vitals = folder("03 · Vitals", [
    req("Vital history (analytics)", "GET", M82, "api/PatientVital/FetchVitalAnalytics",
        query={"fromDate": "{{weekAgo}}", "toDate": "{{today}}", "uhid": "{{uhid}}", "clientId": "{{clientId}}",
               "userId": "{{pid}}", "searchId": "{{vitalSearchIds}}"}),
    req("[W] Add vital", "POST", M82, "api/PatientVital/AddVital", body=vital_body),
])

# ---------------------------------------------------------------- 04 Medicines
medicines = folder("04 · Medicines", [
    req("Medicines by date", "GET", M82, "api/PatientMedicineIntake/FetchPatientMedicineIntakeByDate",
        query={"pid": "{{pid}}", "givenDate": "{{today}}", "clientId": "{{clientId}}"}),
    req("Search medicine (KnowMed brands)", "GET", M82, "api/KnowMedApis/GetBrandList",
        query={"alphabet": "{{medicineSearch}}"},
        tests=FIND + """
const m = findItem(x => x.id);
if (m) pm.environment.set('brandId', m.id);
"""),
    req("Drug interaction", "POST", M82, "api/ADRReport/getDrugIntraction",
        body={"brandId": "{{brandId}}", "medicineName": ""}),
])

# ---------------------------------------------------------------- 05 Symptoms
symptoms = folder("05 · Symptoms", [
    req("Patient symptoms", "GET", M82, "api/PatientPrescription/FetchSymtomsOrDiagnosis",
        query={"uhid": "{{uhid}}", "clientId": "{{clientId}}", "type": "Symptoms"}, headers={"Cache-Control": "no-cache"}),
    req("[W] Add symptoms", "POST", M82, "api/PatientPrescription/AddSymtomsOrDiagnosis",
        body={"uhId": "{{uhid}}", "clientId": "{{clientId}}", "type": "Symptoms", "isFromPatient": True,
              "jsonSymtoms": "[{\"detailID\":0,\"detailsDate\":\"{{nowIso}}\",\"details\":\"Headache\",\"pdmId\":2,"
                             "\"isProvisionalDiagnosis\":0,\"isChronic\":0,\"isStillFeeling\":1}]"}),
])

# ---------------------------------------------------------------- 06 Fluid intake / output
fluid = folder("06 · Fluid intake & output", [
    req("Assigned fluids", "GET", M96, "api/ManualFoodAssign/GetManualFoodAssignList",
        query={"Uhid": "{{uhid}}", "intervalTimeInHour": "24"}, headers={"X-Read-Timeout-Sec": "60"},
        tests=FIND + "const f = findItem(x => x.foodID); if (f) pm.environment.set('waterFoodId', f.foodID);"),
    req("Today's intake", "GET", M96, "api/FoodIntake/FetchIntake",
        query={"Uhid": "{{uhid}}", "entryType": "N", "clientId": "{{clientId}}", "fromDate": "{{today}}"}),
    req("Fluid summary (7 days)", "GET", M96, "api/ManualFoodAssign/FluidSummaryByDateRange",
        query={"Uhid": "{{uhid}}", "fromDate": "{{weekAgo}}", "toDate": "{{today}}"}),
    req("Today's output", "GET", M82, "api/output/FetchOutput",
        query={"uhid": "{{uhid}}", "clientId": "{{clientId}}", "userId": "{{pid}}", "fromdate": "{{today}}"}),
    req("Output summary (7 days)", "GET", M82, "api/output/OutputSummaryByDateRange",
        query={"Uhid": "{{uhid}}", "clientId": "{{clientId}}", "fromDate": "{{weekAgo}}", "toDate": "{{today}}"}),
    req("[W] Add intake (water)", "POST", M96, "api/FoodIntake/AddIntake",
        body={"FoodDate": "{{nowIso}}", "FoodQuantity": "200", "UserID": "{{pid}}", "foodId": "{{waterFoodId}}",
              "clientId": "{{clientId}}", "FoodUnitId": 27, "uhid": "{{uhid}}", "isGiven": 1, "entryType": "N", "isFromPatient": 1},
        pre="if (!pm.environment.get('waterFoodId')) pm.execution.skipRequest();"),
    req("[W] Add output (urine)", "POST", M82, "api/output/AddOutput",
        body={"outputTypeID": 51, "quantity": "150", "unitID": 1, "outputDate": "{{today}} {{nowTime}}:00",
              "colour": "Pale yellow", "userID": "{{pid}}", "clientId": "{{clientId}}", "uhid": "{{uhid}}"}),
])

# ---------------------------------------------------------------- 07 Diet
diet = folder("07 · Diet plan", [
    req("All diet plans", "GET", M96, "api/DietPlan/GetAllDietPlanByPid",
        query={"pid": "{{pid}}", "clientId": "{{clientId}}"}),
    req("Diet plan for today", "GET", M96, "api/DietPlan/GetDietPlanByDay",
        query={"pid": "{{pid}}", "dayId": "{{dayId}}", "clientId": "{{clientId}}"}, headers={"X-Read-Timeout-Sec": "180"},
        desc="Slow on the server: the app waits up to 180 s."),
])

# ---------------------------------------------------------------- 08 Activity
activity = folder("08 · Physical activity", [
    req("Activity master", "GET", M82, "api/ActivityMaster/GetAllActivityMaster",
        tests=FIND + "const a = findItem(x => x.id && x.activityName); if (a) pm.environment.set('activityId', a.id);"),
    req("[W] Add activity", "POST", M82, "api/PatientPhysicalActivityTracker/AddPatientActivity",
        pre="pm.variables.set('activityRemark', 'loadtest-' + Date.now());",
        body={"uhid": "{{uhid}}", "activityId": "{{activityId}}", "timeFrom": "{{nowTime}}:00", "totalTimeInMinutes": 15,
              "remark": "{{activityRemark}}", "userId": "{{pid}}", "clientID": "{{clientId}}"}),
    req("Today's activities", "GET", M82, "api/PatientPhysicalActivityTracker/FetchPatientActivity",
        query={"uhid": "{{uhid}}", "date": "{{today}}", "clientId": "{{clientId}}"},
        tests=FIND + "const a = findItem(x => x.remark && String(x.remark).startsWith('loadtest-')); pm.variables.set('activityRecordId', a ? a.id : '');"),
    req("[W] Remove activity", "DELETE", M82, "api/PatientPhysicalActivityTracker/RemovePatientActivity",
        query={"id": "{{activityRecordId}}", "clientId": "{{clientId}}", "userId": "{{pid}}"},
        pre="if (!pm.variables.get('activityRecordId')) pm.execution.skipRequest();"),
])

# ---------------------------------------------------------------- 09 Allergies
allergy_json = "[{\"detailID\":0,\"detailsDate\":\"{{today}}\",\"details\":\"Load test entry\",\"substanceName\":\"Peanut\",\"allergy\":\"Mild\",\"reaction\":\"Rash\"}]"
allergies = folder("09 · Allergies", [
    req("Medicine allergies", "GET", M82, "api/PatientPrescription/FetchAllergies",
        query={"uhid": "{{uhid}}", "clientId": "{{clientId}}", "typeAllergy": "MedicineAllergy"}),
    req("Food allergies", "GET", M82, "api/PatientPrescription/FetchAllergies",
        query={"uhid": "{{uhid}}", "clientId": "{{clientId}}", "typeAllergy": "FoodAllergy"}),
    req("[W] Add food allergy", "POST", M82, "api/PatientPrescription/AddAllergies",
        query={"typeAllergy": "FoodAllergy"},
        body={"uhId": "{{uhid}}", "jsonAllergies": allergy_json, "userId": 0, "clientId": "{{clientId}}", "isFromPatient": True}),
])

# ---------------------------------------------------------------- 10 Appointments
appointments = folder("10 · Doctors & appointments", [
    req("Departments", "GET", M119, "api/DepartmentMaster/GetAllDepartmentMaster", query={"clientId": "{{clientId}}"},
        desc="The app calls this on 4082, where staging answers 404. It lives on 4119."),
    req("Doctors", "GET", M82, "api/DoctorShiftConfiguration/GetDoctorShiftConfiguration",
        query={"clientId": "{{clientId}}"},
        tests=FIND + "const d = findItem(x => x.doctorId); if (d) pm.environment.set('doctorId', d.doctorId);"),
    req("Doctor profile", "GET", M84, "api/Users/GetDoctorProfile", query={"clientID": "{{clientId}}", "doctorId": "{{doctorId}}"}),
    req("Doctor shift config", "GET", M82, "api/DoctorShiftConfiguration/GetDoctorShiftConfigurationByDoctorId",
        query={"doctorId": "{{doctorId}}", "clientId": "{{clientId}}"}),
    req("Shift type setting", "GET", M82, "api/ShiftMaster/FetchShiftTypeSetting",
        query={"assigneduserId": "{{doctorId}}", "doctorId": "{{doctorId}}", "userId": "{{pid}}", "clientId": "{{clientId}}"},
        desc="The app sends only assigneduserId + clientId and gets 400; doctorId and userId are added so the call does real work."),
    req("Doctor schedule", "GET", M82, "api/DoctorOPDSchedule/FetchSchedule",
        query={"doctorId": "{{doctorId}}", "clientId": "{{clientId}}", "dayId": "{{dayId}}", "userId": "{{pid}}"},
        desc="The app leaves out userId and gets 400; it is added here.",
        tests=FIND + "const s = findItem(x => x.shiftId); if (s) pm.environment.set('shiftId', s.shiftId);"),
    req("Available slots", "GET", M82, "api/DoctorOPDSchedule/FetchAvailableSlots",
        query={"doctorId": "{{doctorId}}", "scheduleDate": "{{tomorrow}}", "userId": "1362", "clientID": "{{clientId}}"},
        tests=FIND + "const s = findItem(x => x.shiftId); if (s) pm.environment.set('shiftId', s.shiftId);"),
    req("Latest token", "GET", M82, "api/PatientRegistration/GetLatestToken",
        query={"doctorId": "{{doctorId}}", "targetDate": "{{tomorrow}}", "shiftId": "{{shiftId}}", "clientId": "{{clientId}}"},
        pre="if (!pm.environment.get('shiftId')) pm.execution.skipRequest();"),
    req("Consent forms", "GET", M119, "api/ConcentMaster/FetchConcent", query={"clientId": "{{clientId}}", "userId": "{{pid}}"},
        desc="The app calls this on 4082 without userId and gets 404. It lives on 4119 and needs userId.",
        tests=FIND + "const c = findItem(x => x.id); if (c) pm.environment.set('consentMasterId', c.id);"),
    req("Appointment history", "GET", M82, "api/PatientRegistration/AppointmentHistory",
        query={"pid": "{{pid}}", "clientId": "{{clientId}}", "userId": "{{pid}}"}),
    req("[B] Add consent", "POST", M82, "api/PatientPrescription/AddConcent",
        body={"patientId": "{{pid}}", "consentMasterId": "{{consentMasterId}}", "clientId": "{{clientId}}"}),
    req("[B] Book appointment", "POST", M82, "api/PatientRegistration/BookAppointment",
        body={"departmentId": "{{departmentId}}", "doctorId": "{{doctorId}}", "uhId": "{{uhid}}", "isOnline": False,
              "clientId": "{{clientId}}", "shiftId": "{{shiftId}}", "appointmentDate": "{{tomorrow}}"},
        desc="Books a real token with the doctor. Runs only with includeBooking=true."),
])

# ---------------------------------------------------------------- 11 Reports
reports = folder("11 · Reports", [
    req("Uploaded reports", "GET", M82, "api/PatientMediaData/FetchMedia", query={"uhid": "{{uhid}}", "ClientId": "{{clientId}}"}),
])

# ---------------------------------------------------------------- 12 Profile
profile = folder("12 · Profile masters", [
    req("States of India", "GET", M119, "api/StateMaster/GetStateMasterByCountryId", query={"id": "101", "clientId": "176"}),
    req("Cities of state", "GET", M119, "api/CityMaster/GetCityMasterByStateId", query={"id": "{{stateId}}", "clientId": "176"}),
])

# ---------------------------------------------------------------- 13 Emergency contacts
contacts = folder("13 · Emergency contacts", [
    req("Emergency contacts", "GET", M82, "api/EmergencyContact/GetEmergencyContactByPid", query={"pid": "{{pid}}", "clientId": "{{clientId}}"}),
    req("[W] Add emergency contact", "POST", M82, "api/EmergencyContact/InsertEmergencyContact",
        pre="pm.variables.set('contactName', 'LoadTest ' + Date.now());",
        body={"id": 0, "pid": "{{pid}}", "contactName": "{{contactName}}", "contactNumber": "9000000000",
              "relationship": "Friend", "userId": "{{pid}}", "clientId": "{{clientId}}"}),
    req("[W] Emergency contacts (find added)", "GET", M82, "api/EmergencyContact/GetEmergencyContactByPid",
        query={"pid": "{{pid}}", "clientId": "{{clientId}}"},
        tests=FIND + "const c = findItem(x => x.contactName === pm.variables.get('contactName')); pm.variables.set('contactId', c ? c.id : '');"),
    req("[W] Remove emergency contact", "DELETE", M82, "api/EmergencyContact/RemoveEmergencyContact",
        query={"id": "{{contactId}}"}, pre="if (!pm.variables.get('contactId')) pm.execution.skipRequest();"),
])

# ---------------------------------------------------------------- 14 Family history
family = folder("14 · Family health history", [
    req("Disease list", "GET", M82, "api/KnowMedApis/getAllDiseaseByAlphabet",
        tests=FIND + "const d = findItem(x => x.id && x.problemName); if (d) pm.environment.set('diseaseId', d.id);"),
    req("Family history", "GET", M82, "api/PatientFamilyHealthHistory/GetPatientFamilyHealthHistory",
        query={"pid": "{{pid}}", "clientId": "{{clientId}}"}),
    req("[W] Add family history", "POST", M82, "api/PatientFamilyHealthHistory/InsertPatientFamilyHealthHistory",
        body={"pid": "{{pid}}", "diseaseId": "{{diseaseId}}", "relationJson": "[1]", "userId": "{{pid}}", "clientId": "{{clientId}}"}),
    req("[W] Family history (find added)", "GET", M82, "api/PatientFamilyHealthHistory/GetPatientFamilyHealthHistory",
        query={"pid": "{{pid}}", "clientId": "{{clientId}}"},
        tests=FIND + "const r = findItem(x => x.id && String(x.diseaseId) === String(pm.environment.get('diseaseId'))); pm.variables.set('familyRowId', r ? r.id : '');"),
    req("[W] Delete family history", "DELETE", M82, "api/PatientFamilyHealthHistory/DeletePatientFamilyHealthHistory",
        query={"id": "{{familyRowId}}", "clientId": "{{clientId}}", "userId": "{{pid}}"},
        pre="if (!pm.variables.get('familyRowId')) pm.execution.skipRequest();"),
])

# ---------------------------------------------------------------- 15 Health record sharing
share = folder("15 · Health record sharing", [
    req("Share links", "GET", M82, "api/PatientHealthShare/GetAllPatientHealthShareLinks", query={"pid": "{{pid}}", "clientId": "{{clientId}}"}),
    req("[E] Generate share link", "POST", M82, "api/PatientHealthShare/GeneratePatientHealthShareLink",
        body={"uhid": "{{uhid}}", "pId": "{{pid}}", "userId": "{{pid}}", "clientId": "{{clientId}}",
              "recipientEmail": "{{shareEmail}}", "patientName": "{{patientName}}"},
        desc="Emails the link. Runs only when shareEmail is set."),
    req("[E] Share links (find added)", "GET", M82, "api/PatientHealthShare/GetAllPatientHealthShareLinks",
        query={"pid": "{{pid}}", "clientId": "{{clientId}}"},
        tests=FIND + "const l = findItem(x => x.id && x.isActive && x.recipientEmail === pm.environment.get('shareEmail')); pm.variables.set('shareLinkId', l ? l.id : '');"),
    req("[E] Revoke share link", "POST", M82, "api/PatientHealthShare/RevokePatientHealthLink",
        query={"id": "{{shareLinkId}}", "clientId": "{{clientId}}"}, pre="if (!pm.variables.get('shareLinkId')) pm.execution.skipRequest();"),
])

# ---------------------------------------------------------------- 16 Video consultation
consult = folder("16 · Video consultation", [
    req("[C] Join call", "POST", M82, "api/consultation/join",
        body={"roomName": "{{roomName}}", "userId": "{{pid}}", "displayName": "{{patientName}}", "role": "patient"}),
    req("[C] End call", "POST", M82, "api/consultation/end",
        body={"roomName": "{{roomName}}", "endedByUserId": "{{pid}}", "reason": "completed"}),
    req("[C] Decline call", "POST", M82, "api/consultation/decline",
        body={"roomName": "{{roomName}}", "patientUserId": "{{pid}}", "reason": "busy"}),
], "Needs a live room a doctor started. Runs only when roomName is set.")

COLLECTION_PRE = """
// Dates the app would send, worked out fresh for every request.
const pad = n => String(n).padStart(2, '0');
const ymd = d => d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate());
const now = new Date();
const day = n => { const d = new Date(now); d.setDate(d.getDate() + n); return ymd(d); };
pm.variables.set('today', ymd(now));
pm.variables.set('tomorrow', day(1));
pm.variables.set('weekAgo', day(-7));
pm.variables.set('nowTime', pad(now.getHours()) + ':' + pad(now.getMinutes()));
pm.variables.set('nowIso', ymd(now) + 'T' + pad(now.getHours()) + ':' + pad(now.getMinutes()) + ':' + pad(now.getSeconds()));
pm.variables.set('dayId', ((now.getDay() + 6) % 7) + 1); // 1 = Monday ... 7 = Sunday

// Which requests run: name prefixes mark the risky ones.
const name = pm.info.requestName || '';
const on = k => String(pm.environment.get(k) || pm.variables.get(k) || '').toLowerCase() === 'true';
const folderLogin = ['Send login OTP', 'Verify OTP', 'Patient details by mobile'].includes(name);
if (folderLogin && !on('doLogin')) pm.execution.skipRequest();
if (name.startsWith('[W]') && !on('includeWrites')) pm.execution.skipRequest();
if (name.startsWith('[B]') && !on('includeBooking')) pm.execution.skipRequest();
if (name.startsWith('[E]') && !pm.environment.get('shareEmail')) pm.execution.skipRequest();
if (name.startsWith('[C]') && !pm.environment.get('roomName')) pm.execution.skipRequest();
"""

COLLECTION_TEST = """
// This backend answers 'no data' as 400/404/500 with {status:0, responseValue:'No record found'}; that counts as handled.
let j; try { j = pm.response.json(); } catch (e) { j = null; }
const msg = j ? String(j.responseValue || j.message || '') : '';
const noData = !!j && j.status === 0 && /no record|not found|no data/i.test(msg);
pm.test('Server handled the request', () => pm.expect(pm.response.code < 400 || noData, pm.response.code + ' ' + pm.response.text().slice(0, 150)).to.be.true);
pm.test('Answered within ' + (pm.environment.get('maxMs') || 3000) + ' ms', () =>
  pm.expect(pm.response.responseTime).to.be.below(Number(pm.environment.get('maxMs') || 3000)));
"""

collection = {
    "info": {
        "_postman_id": str(uuid.uuid4()),
        "name": "Vitalio Patient App · Staging (load test)",
        "description": (
            "Every Vitalio backend call the Android patient app makes, in the order a patient meets them: "
            "login, home, then each feature.\n\n"
            "Name prefixes: [W] writes data (needs includeWrites=true), [B] books with a real doctor "
            "(includeBooking=true), [E] sends an email (shareEmail set), [C] video call (roomName set). "
            "Login runs only with doLogin=true.\n\n"
            "The app sends no auth token, so none is set here."
        ),
        "schema": "https://schema.getpostman.com/json/collection/v2.1.0/collection.json",
    },
    "event": [
        {"listen": "prerequest", "script": {"type": "text/javascript", "exec": js(COLLECTION_PRE)}},
        {"listen": "test", "script": {"type": "text/javascript", "exec": js(COLLECTION_TEST)}},
    ],
    "item": [login, home, vitals, medicines, symptoms, fluid, diet, activity, allergies, appointments,
             reports, profile, contacts, family, share, consult],
}

env_values = {
    "baseUrl": "https://vitaliocis.vitalio.care",
    "mobileNo": "9807039752",
    "uhid": "UHID2628500001",
    "pid": "1121",
    "clientId": "1285",
    "patientName": "Animesh Patient Singh",
    "stateId": "38",
    "otp": "",
    "deviceToken": "loadtest-device",
    "doLogin": "false",
    "includeWrites": "false",
    "includeBooking": "false",
    "shareEmail": "",
    "roomName": "",
    "vitalSearchIds": "4,5",
    "medicineSearch": "para",
    "brandId": "",
    "waterFoodId": "",
    "activityId": "1",
    "doctorId": "2603",
    "departmentId": "3",
    "shiftId": "",
    "consentMasterId": "",
    "diseaseId": "",
    "maxMs": "3000",
}
environment = {
    "id": str(uuid.uuid4()),
    "name": "Vitalio Staging",
    "values": [{"key": k, "value": v, "type": "default", "enabled": True} for k, v in env_values.items()],
    "_postman_variable_scope": "environment",
}

(OUT / "vitalio-staging.postman_collection.json").write_text(json.dumps(collection, indent=2), encoding="utf-8")
(OUT / "vitalio-staging.postman_environment.json").write_text(json.dumps(environment, indent=2), encoding="utf-8")

count = sum(len(f["item"]) for f in collection["item"])
print(f"{count} requests in {len(collection['item'])} folders -> {OUT}")
