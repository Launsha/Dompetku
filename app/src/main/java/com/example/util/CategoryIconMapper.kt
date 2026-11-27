package com.example.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.ChartAmber
import com.example.ui.theme.ChartEmerald
import com.example.ui.theme.ChartOrange
import com.example.ui.theme.ChartRose
import com.example.ui.theme.ChartSky
import com.example.ui.theme.ChartSlate
import com.example.ui.theme.ChartTeal
import com.example.ui.theme.ChartViolet

object CategoryIconMapper {

    fun iconForKey(key: String): ImageVector {
        return when (key.lowercase()) {
            "makan", "restaurant", "food" -> Icons.Rounded.Restaurant
            "transport", "car" -> Icons.Rounded.DirectionsCar
            "belanja", "shopping" -> Icons.Rounded.ShoppingBag
            "tagihan", "receipt", "bill" -> Icons.Rounded.ReceiptLong
            "hiburan", "movie", "entertainment" -> Icons.Rounded.Movie
            "kesehatan", "health", "hospital" -> Icons.Rounded.LocalHospital
            "gaji", "work", "salary" -> Icons.Rounded.Work
            "tunai", "cash" -> Icons.Rounded.Payments
            "bank" -> Icons.Rounded.AccountBalance
            "ewallet", "e-wallet" -> Icons.Rounded.PhoneAndroid
            "dompet", "wallet" -> Icons.Rounded.AccountBalanceWallet
            else -> Icons.Rounded.Category
        }
    }

    fun colorForCategory(nameOrKey: String): Color {
        return when (nameOrKey.lowercase()) {
            "makan" -> ChartOrange
            "transport" -> ChartSky
            "belanja" -> ChartViolet
            "tagihan" -> ChartAmber
            "hiburan" -> ChartRose
            "kesehatan" -> ChartTeal
            "gaji" -> ChartEmerald
            "lainnya" -> ChartSlate
            else -> {
                val palette = listOf(
                    ChartEmerald, ChartSky, ChartAmber, ChartRose,
                    ChartViolet, ChartTeal, ChartOrange, ChartSlate
                )
                palette[kotlin.math.abs(nameOrKey.hashCode()) % palette.size]
            }
        }
    }
}
