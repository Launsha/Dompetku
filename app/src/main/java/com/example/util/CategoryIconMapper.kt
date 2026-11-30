package com.example.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.local.entity.CategoryEntity
import com.example.ui.theme.ChartAmber
import com.example.ui.theme.ChartEmerald
import com.example.ui.theme.ChartOrange
import com.example.ui.theme.ChartRose
import com.example.ui.theme.ChartSky
import com.example.ui.theme.ChartSlate
import com.example.ui.theme.ChartTeal
import com.example.ui.theme.ChartViolet

object CategoryIconMapper {

    val availableCategoryIcons: List<Pair<String, String>> = listOf(
        "makan" to "Makan",
        "kopi" to "Kopi",
        "transport" to "Transport",
        "belanja" to "Belanja",
        "tagihan" to "Tagihan",
        "hiburan" to "Hiburan",
        "kesehatan" to "Kesehatan",
        "gaji" to "Gaji",
        "tabungan" to "Tabungan",
        "rumah" to "Rumah",
        "pendidikan" to "Pendidikan",
        "perjalanan" to "Perjalanan",
        "hadiah" to "Hadiah",
        "hewan" to "Peliharaan",
        "lainnya" to "Lainnya"
    )

    val availableCategoryHexColors: List<String> = listOf(
        "#10B981", "#0EA5E9", "#8B5CF6", "#F59E0B",
        "#F43F5E", "#14B8A6", "#F97316", "#2563EB",
        "#EC4899", "#64748B"
    )

    fun iconForKey(key: String): ImageVector {
        return when (key.lowercase()) {
            "makan", "restaurant", "food" -> Icons.Rounded.Restaurant
            "kopi", "cafe" -> Icons.Rounded.LocalCafe
            "transport", "car" -> Icons.Rounded.DirectionsCar
            "belanja", "shopping" -> Icons.Rounded.ShoppingBag
            "tagihan", "receipt", "bill" -> Icons.Rounded.ReceiptLong
            "hiburan", "movie", "entertainment" -> Icons.Rounded.Movie
            "kesehatan", "health", "hospital" -> Icons.Rounded.LocalHospital
            "gaji", "work", "salary" -> Icons.Rounded.Work
            "tabungan", "savings" -> Icons.Rounded.Savings
            "rumah", "home" -> Icons.Rounded.Home
            "pendidikan", "school" -> Icons.Rounded.School
            "perjalanan", "travel", "flight" -> Icons.Rounded.Flight
            "hadiah", "gift" -> Icons.Rounded.CardGiftcard
            "hewan", "pets" -> Icons.Rounded.Pets
            "tunai", "cash" -> Icons.Rounded.Payments
            "bank" -> Icons.Rounded.AccountBalance
            "ewallet", "e-wallet" -> Icons.Rounded.PhoneAndroid
            "dompet", "wallet" -> Icons.Rounded.AccountBalanceWallet
            else -> Icons.Rounded.Category
        }
    }

    fun colorForCategory(category: CategoryEntity): Color {
        val parsed = parseHexColorOrNull(category.colorHex)
        if (parsed != null && category.colorHex != "#64748B") return parsed
        return colorForCategory(category.name)
    }

    fun colorForCategory(nameOrKey: String): Color {
        parseHexColorOrNull(nameOrKey)?.let { return it }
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

    fun parseHexColorOrNull(hex: String): Color? {
        val clean = hex.trim().removePrefix("#")
        if (clean.length != 6 && clean.length != 8) return null
        return runCatching {
            val parsedLong = clean.toLong(16)
            val argb = if (clean.length == 6) (0xFF000000L or parsedLong) else parsedLong
            Color(argb.toInt())
        }.getOrNull()
    }
}
