package com.critetiontech.ctvitalio.domain.usecase.subscription

import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.domain.repository.SubscriptionRepository
import com.critetiontech.ctvitalio.model.PatientBill
import com.critetiontech.ctvitalio.model.PatientBillItem
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import java.lang.reflect.Proxy

class FetchPaymentHistoryUseCaseTest {

    /** A repository whose only working method is fetchBills. */
    private fun repository(bills: DomainResult<List<PatientBill>>): SubscriptionRepository =
        Proxy.newProxyInstance(javaClass.classLoader, arrayOf(SubscriptionRepository::class.java)) { _, method, _ ->
            check(method.name == "fetchBills") { "unexpected call: ${method.name}" }
            bills
        } as SubscriptionRepository

    private fun bill(id: Long, itemId: Int, date: String?) =
        PatientBill(billMasterId = id, billDateTime = date, billItems = listOf(PatientBillItem(itemId = itemId)))

    @Test
    fun `keeps subscription bills only, newest first, undated last`() = runBlocking {
        val sub = PatientBill.SUBSCRIPTION_ITEM_ID
        val bills = listOf(
            bill(1, sub, "2026-10-01T10:00:00.1"),
            bill(2, 5, "2026-12-01T10:00:00"),
            bill(3, sub, null),
            bill(4, sub, "2026-12-21T12:07:49.137"),
        )
        val result = FetchPaymentHistoryUseCase(repository(DomainResult.Success(bills)))("U1", 45, 13)
        assertEquals(listOf(4L, 1L, 3L), (result as DomainResult.Success).data.map { it.billMasterId })
    }

    @Test
    fun `passes a failure through`() = runBlocking {
        val error = DomainResult.Error(Exception("HTTP 500"))
        assertSame(error, FetchPaymentHistoryUseCase(repository(error))("U1", 45, 13))
    }
}
