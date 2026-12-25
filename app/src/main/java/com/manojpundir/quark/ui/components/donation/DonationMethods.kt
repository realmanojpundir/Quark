package com.manojpundir.quark.ui.components.donation

import android.net.Uri

internal const val UPI_ID = "realmanojpundir@okhdfcbank"
internal const val UPI_PAYEE_NAME = "Manoj Kumar"

internal val UPI_PAYMENT_URI: String =
    Uri
        .Builder()
        .scheme("upi")
        .authority("pay")
        .appendQueryParameter("pa", UPI_ID)
        .appendQueryParameter("pn", UPI_PAYEE_NAME)
        .appendQueryParameter("cu", "INR")
        .build()
        .toString()
