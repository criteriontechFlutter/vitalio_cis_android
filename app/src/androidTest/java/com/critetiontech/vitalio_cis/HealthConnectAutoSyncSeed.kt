package com.critetiontech.ctvitalio

import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.BloodPressureRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.units.Pressure
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.critetiontech.ctvitalio.healthconnect.WearableData
import com.critetiontech.ctvitalio.healthconnect.WearableSync
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

/**
 * Manual helper for checking automatic sync on a device: turns auto-sync on and writes one new
 * heart-rate and blood-pressure reading to Health Connect, without syncing. The background job
 * or the next app launch is then expected to send them to the server on its own.
 *
 * Run alone with instrumentation args `hr` and `sys`/`dia` to pick the values, e.g.
 * `am instrument -w -e class com.critetiontech.ctvitalio.HealthConnectAutoSyncSeed -e hr 88 -e sys 118 -e dia 76 ...`
 */
@RunWith(AndroidJUnit4::class)
class HealthConnectAutoSyncSeed {

    @Test
    fun seedNewReading() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val args = InstrumentationRegistry.getArguments()
        assumeTrue(HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE)

        (WearableData.RECORD_TYPES.flatMap {
            listOf(HealthPermission.getReadPermission(it), HealthPermission.getWritePermission(it))
        } + WearableData.BACKGROUND_PERMISSION)
            .forEach { instrumentation.uiAutomation.grantRuntimePermission(context.packageName, it) }
        val client = HealthConnectClient.getOrCreate(context)

        WearableSync.setAutoSync(context, true)
        assertTrue("background reads unavailable", WearableSync.canReadInBackground(client))

        val hr = args.getString("hr")?.toLong() ?: 88L
        val sys = args.getString("sys")?.toDouble() ?: 118.0
        val dia = args.getString("dia")?.toDouble() ?: 76.0
        val now = Instant.now().truncatedTo(ChronoUnit.SECONDS)
        val zone = ZoneOffset.systemDefault().rules.getOffset(now)
        client.insertRecords(
            listOf(
                HeartRateRecord(now, zone, now.plusSeconds(10), zone, listOf(HeartRateRecord.Sample(now, hr)), Metadata.manualEntry()),
                BloodPressureRecord(
                    time = now, zoneOffset = zone, metadata = Metadata.manualEntry(),
                    systolic = Pressure.millimetersOfMercury(sys), diastolic = Pressure.millimetersOfMercury(dia)
                )
            )
        )
        println("SEEDED hr=$hr bp=${sys.toInt()}/${dia.toInt()} at $now")
    }
}
