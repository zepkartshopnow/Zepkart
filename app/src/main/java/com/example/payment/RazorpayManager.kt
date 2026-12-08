package com.example.payment

import android.app.Activity
import android.util.Log
import com.example.BuildConfig
import com.razorpay.Checkout
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import org.json.JSONObject
import kotlin.math.roundToLong

sealed interface RazorpayOutcome {
    data class Success(val paymentId: String) : RazorpayOutcome
    data class Failure(val code: Int, val description: String) : RazorpayOutcome
}

object RazorpayManager {
    private val _outcomes = MutableSharedFlow<RazorpayOutcome>(extraBufferCapacity = 4)
    val outcomes: SharedFlow<RazorpayOutcome> = _outcomes.asSharedFlow()

    val configuredKeyId: String
        get() = BuildConfig.RAZORPAY_KEY_ID.trim()

    val isConfigured: Boolean
        get() {
            val key = configuredKeyId
            return key.isNotBlank() &&
                !key.contains("REPLACE_WITH", ignoreCase = true) &&
                key.startsWith("rzp_")
        }

    fun startCheckout(
        activity: Activity,
        amountInr: Double,
        shopName: String,
        customerName: String,
        customerEmail: String,
        customerPhone: String,
        description: String
    ): Result<Unit> {
        if (!isConfigured) {
            return Result.failure(
                IllegalStateException(
                    "Razorpay Key ID is not configured. Add RAZORPAY_KEY_ID in the AI Studio Secrets panel."
                )
            )
        }
        return try {
            Checkout.preload(activity.applicationContext)
            val checkout = Checkout()
            checkout.setKeyID(configuredKeyId)

            val amountPaise = (amountInr * 100.0).roundToLong().coerceAtLeast(100L)
            val options = JSONObject().apply {
                put("name", shopName.ifBlank { "ZEPKART" })
                put("description", description.take(120))
                put("currency", "INR")
                put("amount", amountPaise)
                put("theme", JSONObject().apply {
                    put("color", "#133EA4")
                })
                put("prefill", JSONObject().apply {
                    if (customerEmail.isNotBlank()) put("email", customerEmail)
                    if (customerPhone.isNotBlank()) put("contact", customerPhone)
                    if (customerName.isNotBlank()) put("name", customerName)
                })
            }
            checkout.open(activity, options)
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("RazorpayManager", "Failed to launch Razorpay Checkout", e)
            Result.failure(e)
        }
    }

    fun emitSuccess(paymentId: String) {
        _outcomes.tryEmit(RazorpayOutcome.Success(paymentId))
    }

    fun emitFailure(code: Int, description: String) {
        _outcomes.tryEmit(RazorpayOutcome.Failure(code, description))
    }
}
