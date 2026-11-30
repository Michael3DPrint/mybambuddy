package io.github.michael3dprint.mybambuddy.data.api

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiResultTest {
    @Test
    fun `dataOrEmpty returns the list on success`() = assertEquals(listOf(1), ApiResult.Success(listOf(1)).dataOrEmpty())

    @Test
    fun `dataOrEmpty is empty on an error`() {
        val error: ApiResult<List<Int>> = ApiResult.Error(message = "n/a", errorType = ApiErrorType.UNSUPPORTED)
        assertTrue(error.dataOrEmpty().isEmpty())
    }
}
