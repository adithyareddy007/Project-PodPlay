package com.podplay.app.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Request
import okhttp3.Response
import okio.Timeout
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException

class ProviderRequestsTest {
    @Test
    fun cancellationCancelsAnInFlightCall() = runBlocking {
        val call = PendingCall()
        val request = launch { call.awaitResult { error("No response was delivered") } }
        call.enqueued.await()
        request.cancelAndJoin()
        assertTrue(call.isCanceled())
    }

    @Test
    fun providerResultRethrowsCancellationAndReportsRequestFailure() = runBlocking {
        val cancel = CancellationException("Cancelled")
        try {
            providerResult { throw cancel }
            fail("Cancellation must propagate")
        } catch (thrown: CancellationException) {
            assertSame(cancel, thrown)
        }
        val network = IOException("Request failed")
        assertSame(network, providerResult { throw network }.exceptionOrNull())
    }

    private class PendingCall : Call {
        val enqueued = CompletableDeferred<Unit>()
        private var canceled = false

        override fun enqueue(responseCallback: Callback) {
            enqueued.complete(Unit)
        }

        override fun cancel() {
            canceled = true
        }

        override fun request(): Request = Request.Builder().url("https://example.invalid").build()
        override fun execute(): Response = error("Expected an asynchronous call")
        override fun isExecuted(): Boolean = enqueued.isCompleted
        override fun isCanceled(): Boolean = canceled
        override fun timeout(): Timeout = Timeout.NONE
        override fun clone(): Call = PendingCall()
    }
}
