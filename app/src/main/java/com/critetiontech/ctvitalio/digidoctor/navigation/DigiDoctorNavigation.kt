package com.critetiontech.ctvitalio.digidoctor.navigation

import android.net.Uri
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavController
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.critetiontech.ctvitalio.digidoctor.DigiDoctorConfig
import com.critetiontech.ctvitalio.digidoctor.domain.model.InvestigationBill
import com.critetiontech.ctvitalio.digidoctor.domain.model.PrescriptionVisit
import com.critetiontech.ctvitalio.digidoctor.ui.investigation.InvestigationScreen
import com.critetiontech.ctvitalio.digidoctor.ui.investigation.LabReportScreen
import com.critetiontech.ctvitalio.digidoctor.ui.investigation.MicrobiologyReportScreen
import com.critetiontech.ctvitalio.digidoctor.ui.investigation.ParameterTrendScreen
import com.critetiontech.ctvitalio.digidoctor.ui.investigation.RadiologyReportScreen
import com.critetiontech.ctvitalio.digidoctor.ui.prescription.PrescriptionDetailScreen
import com.critetiontech.ctvitalio.digidoctor.ui.prescription.PrescriptionScreen
import com.critetiontech.ctvitalio.utils.PrefsManager
import com.critetiontech.ctvitalio.ui.navigation.LocalNavController

object DigiDoctorRoutes {
    const val INVESTIGATIONS = "dd_investigations"
    internal const val LAB_REPORT = "dd_lab_report"
    internal const val RADIOLOGY_REPORT = "dd_radiology_report"
    internal const val MICROBIOLOGY_REPORT = "dd_microbiology_report"
    internal const val PARAMETER_TREND = "dd_parameter_trend"
    const val PRESCRIPTIONS = "dd_prescriptions"
    internal const val PRESCRIPTION_DETAIL = "dd_prescription_detail"

    /** Query string of a bill's fields, so a detail screen can rebuild it. */
    private const val BILL_ARGS =
        "?bill={bill}&date={date}&cat={cat}&catName={catName}&sub={sub}&subName={subName}&items={items}&type={type}"

    internal val labReportPattern = LAB_REPORT + BILL_ARGS
    internal val radiologyReportPattern = RADIOLOGY_REPORT + BILL_ARGS
    internal val microbiologyReportPattern = MICROBIOLOGY_REPORT + BILL_ARGS
    internal const val PARAMETER_TREND_PATTERN = "$PARAMETER_TREND?id={id}&name={name}&unit={unit}"
    internal const val PRESCRIPTION_DETAIL_PATTERN = "$PRESCRIPTION_DETAIL?id={id}&date={date}&doctor={doctor}&dept={dept}"

    internal fun prescriptionDetail(v: PrescriptionVisit) =
        "$PRESCRIPTION_DETAIL?id=${v.id}&date=${e(v.date)}&doctor=${e(v.doctor)}&dept=${e(v.department)}"

    internal fun withBill(route: String, b: InvestigationBill): String =
        route + "?bill=${e(b.billNo)}&date=${e(b.collectionDate)}&cat=${b.categoryId}&catName=${e(b.categoryName)}" +
            "&sub=${b.subCategoryId}&subName=${e(b.subCategoryName)}&items=${e(b.itemNames)}&type=${b.type}"

    internal fun parameterTrend(id: Int, name: String, unit: String) =
        "$PARAMETER_TREND?id=$id&name=${e(name)}&unit=${e(unit)}"

    internal fun billFrom(args: Bundle?) = InvestigationBill(
        billNo = args.str("bill"),
        collectionDate = args.str("date"),
        categoryId = args.str("cat").toIntOrNull() ?: 0,
        categoryName = args.str("catName"),
        subCategoryId = args.str("sub").toIntOrNull() ?: 0,
        subCategoryName = args.str("subName"),
        itemNames = args.str("items"),
        testCount = 0,
        type = args.str("type").toIntOrNull() ?: 1,
    )

    /** Every query argument is an optional string, so an empty field never breaks the match. */
    internal fun stringArgs(vararg names: String): List<NamedNavArgument> =
        names.map { navArgument(it) { type = NavType.StringType; defaultValue = "" } }

    internal val billArgs = stringArgs("bill", "date", "cat", "catName", "sub", "subName", "items", "type")

    private fun Bundle?.str(key: String) = this?.getString(key).orEmpty()
    private fun e(value: String) = Uri.encode(value)
}

/** Opens the screen that fits a bill: microbiology bills (type 2) show their culture report. */
internal fun NavController.openLabBill(bill: InvestigationBill) = navigate(
    DigiDoctorRoutes.withBill(
        if (bill.type == 2) DigiDoctorRoutes.MICROBIOLOGY_REPORT else DigiDoctorRoutes.LAB_REPORT, bill,
    ),
)

internal fun NavController.openRadiologyBill(bill: InvestigationBill) =
    navigate(DigiDoctorRoutes.withBill(DigiDoctorRoutes.RADIOLOGY_REPORT, bill))

internal fun NavController.openMicrobiologyBill(bill: InvestigationBill) =
    navigate(DigiDoctorRoutes.withBill(DigiDoctorRoutes.MICROBIOLOGY_REPORT, bill))

internal fun NavController.openPrescription(visit: PrescriptionVisit) =
    navigate(DigiDoctorRoutes.prescriptionDetail(visit))

internal fun NavController.openParameterTrend(id: Int, name: String, unit: String) =
    navigate(DigiDoctorRoutes.parameterTrend(id, name, unit))

/** Every Digi Doctor screen. Call once inside the app's NavHost. */
fun NavGraphBuilder.digiDoctorGraph() {
    composable(DigiDoctorRoutes.INVESTIGATIONS) { ClientGate { InvestigationScreen() } }
    composable(DigiDoctorRoutes.PRESCRIPTIONS) { ClientGate { PrescriptionScreen() } }
    composable(
        DigiDoctorRoutes.PRESCRIPTION_DETAIL_PATTERN,
        arguments = DigiDoctorRoutes.stringArgs("id", "date", "doctor", "dept"),
    ) { entry ->
        val args = entry.arguments
        ClientGate {
            PrescriptionDetailScreen(
                visitId = args?.getString("id")?.toLongOrNull() ?: 0L,
                date = args?.getString("date").orEmpty(),
                doctor = args?.getString("doctor").orEmpty(),
                department = args?.getString("dept").orEmpty(),
            )
        }
    }
    composable(DigiDoctorRoutes.labReportPattern, arguments = DigiDoctorRoutes.billArgs) { entry ->
        ClientGate { LabReportScreen(DigiDoctorRoutes.billFrom(entry.arguments)) }
    }
    composable(DigiDoctorRoutes.radiologyReportPattern, arguments = DigiDoctorRoutes.billArgs) { entry ->
        ClientGate { RadiologyReportScreen(DigiDoctorRoutes.billFrom(entry.arguments)) }
    }
    composable(DigiDoctorRoutes.microbiologyReportPattern, arguments = DigiDoctorRoutes.billArgs) { entry ->
        ClientGate { MicrobiologyReportScreen(DigiDoctorRoutes.billFrom(entry.arguments)) }
    }
    composable(
        DigiDoctorRoutes.PARAMETER_TREND_PATTERN,
        arguments = DigiDoctorRoutes.stringArgs("id", "name", "unit"),
    ) { entry ->
        val args = entry.arguments
        ClientGate {
            ParameterTrendScreen(
                parameterId = args?.getString("id")?.toIntOrNull() ?: 0,
                name = args?.getString("name").orEmpty(),
                unit = args?.getString("unit").orEmpty(),
            )
        }
    }
}

/** Shows [content] only to the Digi Doctor client; anyone else is sent back. */
@Composable
private fun ClientGate(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val allowed = remember { DigiDoctorConfig.isEnabledFor(PrefsManager(context).getPatient()) }
    if (allowed) {
        content()
    } else {
        val navController = LocalNavController.current
        LaunchedEffect(Unit) { navController.popBackStack() }
    }
}

/** Whether the signed-in patient gets the Digi Doctor features; for entry points elsewhere in the app. */
@Composable
fun rememberDigiDoctorEnabled(): Boolean {
    val context = LocalContext.current
    return remember { DigiDoctorConfig.isEnabledFor(PrefsManager(context).getPatient()) }
}
