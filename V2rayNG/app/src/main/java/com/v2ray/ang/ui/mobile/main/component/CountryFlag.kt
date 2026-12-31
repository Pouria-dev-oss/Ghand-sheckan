package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/** Country flags are drawn as actual flag artwork, never as platform emoji glyphs. */
internal fun countryCodeForServer(serverName: String): String? {
    // Subscription names often start with a country-flag emoji. Decode its two regional
    // indicator symbols first, instead of guessing from the rest of the server label.
    val regional = serverName.codePoints().toArray()
        .filter { it in 0x1F1E6..0x1F1FF }
        .take(2)
    if (regional.size == 2) {
        return buildString {
            regional.forEach { append(('A'.code + it - 0x1F1E6).toChar()) }
        }
    }
    val s = serverName.lowercase()
    return when {
        listOf("iran", "ایران", "persia", "tehran", "iranian").any(s::contains) -> "IR"
        listOf("germany", "deutschland", "فرانکفورت", "آلمان", "frankfurt").any(s::contains) -> "DE"
        listOf("turkey", "turkiye", "ترکیه", "istanbul", "ankara").any(s::contains) -> "TR"
        listOf("netherlands", "holland", "هلند", "amsterdam").any(s::contains) -> "NL"
        listOf("france", "فرانسه", "paris").any(s::contains) -> "FR"
        listOf("united states", "usa", "america", "آمریکا", "new york", "los angeles").any(s::contains) -> "US"
        listOf("united kingdom", "england", "britain", "uk", "لندن").any(s::contains) -> "GB"
        listOf("japan", "ژاپن", "tokyo").any(s::contains) -> "JP"
        listOf("singapore", "سنگاپور").any(s::contains) -> "SG"
        listOf("finland", "فنلاند", "helsinki").any(s::contains) -> "FI"
        listOf("sweden", "سوئد", "stockholm").any(s::contains) -> "SE"
        listOf("canada", "کانادا", "toronto").any(s::contains) -> "CA"
        listOf("russia", "روسیه", "moscow").any(s::contains) -> "RU"
        listOf("ukraine", "اوکراین", "kyiv").any(s::contains) -> "UA"
        listOf("poland", "لهستان", "warsaw").any(s::contains) -> "PL"
        listOf("switzerland", "سوئیس", "zurich").any(s::contains) -> "CH"
        listOf("uae", "emirates", "امارات", "dubai").any(s::contains) -> "AE"
        listOf("india", "هند", "mumbai").any(s::contains) -> "IN"
        listOf("brazil", "برزیل", "sao paulo").any(s::contains) -> "BR"
        listOf("australia", "استرالیا", "sydney").any(s::contains) -> "AU"
        listOf("hong kong", "هنگ کنگ").any(s::contains) -> "HK"
        listOf("south korea", "korea", "کره").any(s::contains) -> "KR"
        listOf("italy", "ایتالیا", "rome", "milan").any(s::contains) -> "IT"
        listOf("spain", "اسپانیا", "madrid").any(s::contains) -> "ES"
        listOf("norway", "نروژ", "oslo").any(s::contains) -> "NO"
        listOf("denmark", "دانمارک", "copenhagen").any(s::contains) -> "DK"
        listOf("belgium", "بلژیک", "brussels").any(s::contains) -> "BE"
        listOf("austria", "اتریش", "vienna").any(s::contains) -> "AT"
        listOf("portugal", "پرتغال", "lisbon").any(s::contains) -> "PT"
        listOf("greece", "یونان", "athens").any(s::contains) -> "GR"
        else -> {
            val codes = listOf("ir", "de", "tr", "nl", "fr", "us", "gb", "jp", "sg", "fi", "se", "ca", "ru", "ua", "pl", "ch", "ae", "in", "br", "au", "hk", "kr", "it", "es", "no", "dk", "be", "at", "pt", "gr")
            codes.firstOrNull { Regex("(^|[^a-z])$it([^a-z]|$)").containsMatchIn(s) }?.uppercase()
        }
    }
}

@Composable
internal fun CountryFlag(serverName: String, modifier: Modifier = Modifier) {
    val code = countryCodeForServer(serverName) ?: return
    Canvas(
        modifier = modifier
            .size(width = 30.dp, height = 20.dp)
            .aspectRatio(1.5f)
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF18263A))
            .border(0.7.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(4.dp))
    ) {
        val w = size.width
        val h = size.height
        fun stripe(color: Color, index: Int, count: Int = 3) {
            drawRect(color, Offset(0f, h * index / count), Size(w, h / count + 1f))
        }
        when (code) {
            "IR" -> {
                stripe(Color(0xFF239B56), 0)
                stripe(Color.White, 1)
                stripe(Color(0xFFDA343B), 2)
                // Lion and Sun, drawn as a compact heraldic silhouette on the white band.
                val gold = Color(0xFFD5A12F)
                val ink = Color(0xFF2B2115)
                val cx = w * 0.51f
                val cy = h * 0.49f
                for (i in 0 until 16) {
                    val angle = Math.toRadians(i * 22.5)
                    val inner = h * 0.16f
                    val outer = h * 0.34f
                    drawLine(
                        gold,
                        Offset(cx + kotlin.math.cos(angle).toFloat() * inner, cy + kotlin.math.sin(angle).toFloat() * inner),
                        Offset(cx + kotlin.math.cos(angle).toFloat() * outer, cy + kotlin.math.sin(angle).toFloat() * outer),
                        strokeWidth = h * 0.035f
                    )
                }
                drawCircle(gold, h * 0.105f, Offset(cx, cy))
                // Body, raised head and layered mane.
                drawOval(gold, Offset(w * 0.35f, h * 0.45f), Size(w * 0.34f, h * 0.20f))
                drawCircle(gold, h * 0.105f, Offset(w * 0.66f, h * 0.43f))
                val mane = Path().apply {
                    moveTo(w * 0.58f, h * 0.39f)
                    lineTo(w * 0.60f, h * 0.28f)
                    lineTo(w * 0.65f, h * 0.34f)
                    lineTo(w * 0.70f, h * 0.28f)
                    lineTo(w * 0.72f, h * 0.40f)
                    lineTo(w * 0.69f, h * 0.53f)
                    lineTo(w * 0.60f, h * 0.53f)
                    close()
                }
                drawPath(mane, gold)
                // Four legs and paws.
                listOf(0.39f, 0.47f, 0.59f, 0.66f).forEachIndexed { index, x ->
                    val top = if (index < 2) h * 0.58f else h * 0.57f
                    drawLine(gold, Offset(w * x, top), Offset(w * (x - 0.015f), h * 0.78f), h * 0.045f)
                    drawLine(ink, Offset(w * (x - 0.04f), h * 0.78f), Offset(w * (x + 0.035f), h * 0.78f), h * 0.025f)
                }
                // Curved tail and upright sword.
                val tail = Path().apply {
                    moveTo(w * 0.36f, h * 0.49f)
                    cubicTo(w * 0.20f, h * 0.43f, w * 0.27f, h * 0.24f, w * 0.40f, h * 0.31f)
                }
                drawPath(tail, ink, style = Stroke(width = h * 0.035f))
                drawLine(ink, Offset(w * 0.70f, h * 0.39f), Offset(w * 0.79f, h * 0.17f), h * 0.035f)
                drawLine(gold, Offset(w * 0.70f, h * 0.39f), Offset(w * 0.79f, h * 0.17f), h * 0.018f)
                drawLine(ink, Offset(w * 0.73f, h * 0.31f), Offset(w * 0.82f, h * 0.35f), h * 0.035f)
                drawLine(gold, Offset(w * 0.73f, h * 0.31f), Offset(w * 0.82f, h * 0.35f), h * 0.018f)
                // Fine dark outline gives the miniature emblem the crisp printed-flag finish.
                drawCircle(Color.Transparent, h * 0.105f, Offset(cx, cy), style = Stroke(width = h * 0.012f))
            }
            "DE" -> { stripe(Color(0xFF171717),0); stripe(Color(0xFFDD2434),1); stripe(Color(0xFFFFCE45),2) }
            "NL" -> { stripe(Color(0xFFAE1C28),0); stripe(Color.White,1); stripe(Color(0xFF21468B),2) }
            "FR" -> { drawRect(Color(0xFF1B3F9B),size=Size(w/3,h)); drawRect(Color.White,Offset(w/3,0f),Size(w/3,h)); drawRect(Color(0xFFE43D4D),Offset(w*2/3,0f),Size(w/3,h)) }
            "IT" -> { drawRect(Color(0xFF16834B),size=Size(w/3,h)); drawRect(Color.White,Offset(w/3,0f),Size(w/3,h)); drawRect(Color(0xFFD83B43),Offset(w*2/3,0f),Size(w/3,h)) }
            "ES" -> { stripe(Color(0xFFB91F32),0); drawRect(Color(0xFFFFC928),Offset(0f,h/3),Size(w,h/3)); stripe(Color(0xFFB91F32),2) }
            "NO" -> { drawRect(Color(0xFFBA253A)); drawRect(Color.White,Offset(w*.27f,0f),Size(w*.18f,h)); drawRect(Color.White,Offset(0f,h*.39f),Size(w,h*.22f)); drawRect(Color(0xFF244477),Offset(w*.31f,0f),Size(w*.10f,h)); drawRect(Color(0xFF244477),Offset(0f,h*.44f),Size(w,h*.12f)) }
            "DK" -> { drawRect(Color(0xFFC52A3A)); drawRect(Color.White,Offset(w*.30f,0f),Size(w*.12f,h)); drawRect(Color.White,Offset(0f,h*.42f),Size(w,h*.16f)) }
            "BE" -> { drawRect(Color(0xFF171717),size=Size(w/3,h)); drawRect(Color(0xFFFFD447),Offset(w/3,0f),Size(w/3,h)); drawRect(Color(0xFFDC2945),Offset(w*2/3,0f),Size(w/3,h)) }
            "AT" -> { stripe(Color(0xFFDC2945),0); stripe(Color.White,1); stripe(Color(0xFFDC2945),2) }
            "PT" -> { drawRect(Color(0xFF16834B),size=Size(w*.42f,h)); drawRect(Color(0xFFDC2945),Offset(w*.42f,0f),Size(w*.58f,h)); drawCircle(Color(0xFFFFD447),h*.12f,Offset(w*.42f,h*.5f)) }
            "GR" -> { drawRect(Color(0xFF2455A4)); for(i in 0..4) drawRect(Color.White,Offset(0f,h*i/9*2),Size(w,h/9)); drawRect(Color.White,Offset(w*.28f,0f),Size(w*.12f,h*.56f)); drawRect(Color.White,Offset(0f,h*.22f),Size(w*.56f,h*.12f)) }
            "TR" -> { drawRect(Color(0xFFE32636)); drawCircle(Color.White,h*.25f,Offset(w*.43f,h*.5f)); drawCircle(Color(0xFFE32636),h*.20f,Offset(w*.47f,h*.5f)); drawCircle(Color.White,h*.055f,Offset(w*.61f,h*.5f)) }
            "JP" -> { drawRect(Color.White); drawCircle(Color(0xFFBC002D),h*.27f,Offset(w*.5f,h*.5f)) }
            "US" -> { for(i in 0..6) drawRect(if(i%2==0) Color(0xFFB22234) else Color.White,Offset(0f,h*i/13),Size(w,h/13+1)); drawRect(Color(0xFF3C3B6E),Offset(0f,0f),Size(w*.43f,h*.54f)) }
            "GB" -> { drawRect(Color(0xFF244477)); drawLine(Color.White,Offset(0f,0f),Offset(w,h),h*.28f); drawLine(Color.White,Offset(w,0f),Offset(0f,h),h*.28f); drawLine(Color(0xFFCE293D),Offset(0f,0f),Offset(w,h),h*.11f); drawLine(Color(0xFFCE293D),Offset(w,0f),Offset(0f,h),h*.11f); drawRect(Color.White,Offset(w*.41f,0f),Size(w*.18f,h)); drawRect(Color.White,Offset(0f,h*.36f),Size(w,h*.28f)); drawRect(Color(0xFFCE293D),Offset(w*.45f,0f),Size(w*.10f,h)); drawRect(Color(0xFFCE293D),Offset(0f,h*.43f),Size(w,h*.14f)) }
            "CA" -> { drawRect(Color.White); drawRect(Color(0xFFD52B1E),size=Size(w*.25f,h)); drawRect(Color(0xFFD52B1E),Offset(w*.75f,0f),Size(w*.25f,h)); val leaf=Path().apply{moveTo(w*.5f,h*.25f);lineTo(w*.56f,h*.43f);lineTo(w*.64f,h*.38f);lineTo(w*.59f,h*.52f);lineTo(w*.62f,h*.67f);lineTo(w*.5f,h*.61f);lineTo(w*.38f,h*.67f);lineTo(w*.41f,h*.52f);lineTo(w*.36f,h*.38f);lineTo(w*.44f,h*.43f);close()};drawPath(leaf,Color(0xFFD52B1E) )}
            "RU" -> { stripe(Color.White,0); stripe(Color(0xFF2455A4),1); stripe(Color(0xFFD52B1E),2) }
            "UA" -> { drawRect(Color(0xFF2474C6),size=Size(w,h/2)); drawRect(Color(0xFFFFD83D),Offset(0f,h/2),Size(w,h/2)) }
            "PL" -> { drawRect(Color.White,size=Size(w,h/2)); drawRect(Color(0xFFDC2945),Offset(0f,h/2),Size(w,h/2)) }
            "CH" -> { drawRect(Color(0xFFD52B1E)); drawRect(Color.White,Offset(w*.42f,h*.20f),Size(w*.16f,h*.60f)); drawRect(Color.White,Offset(w*.30f,h*.40f),Size(w*.40f,h*.20f)) }
            "AE" -> { drawRect(Color(0xFFCE293D),size=Size(w*.25f,h)); drawRect(Color(0xFF16834B),Offset(w*.25f,0f),Size(w*.75f,h/3)); drawRect(Color.White,Offset(w*.25f,h/3),Size(w*.75f,h/3)); drawRect(Color(0xFF171717),Offset(w*.25f,h*2/3),Size(w*.75f,h/3)) }
            "IN" -> { stripe(Color(0xFFFF9933),0); stripe(Color.White,1); stripe(Color(0xFF138808),2); drawCircle(Color(0xFF2455A4),h*.10f,Offset(w*.5f,h*.5f),style=Stroke(h*.018f)) }
            "BR" -> { drawRect(Color(0xFF229E45)); val diamond=Path().apply{moveTo(w*.5f,h*.12f);lineTo(w*.88f,h*.5f);lineTo(w*.5f,h*.88f);lineTo(w*.12f,h*.5f);close()};drawPath(diamond,Color(0xFFFFD447));drawCircle(Color(0xFF2455A4),h*.22f,Offset(w*.5f,h*.5f)) }
            "FI" -> { drawRect(Color.White); drawRect(Color(0xFF2455A4),Offset(w*.28f,0f),Size(w*.16f,h)); drawRect(Color(0xFF2455A4),Offset(0f,h*.40f),Size(w,h*.20f)) }
            "SE" -> { drawRect(Color(0xFF1766A5)); drawRect(Color(0xFFFFD447),Offset(w*.30f,0f),Size(w*.12f,h)); drawRect(Color(0xFFFFD447),Offset(0f,h*.42f),Size(w,h*.16f)) }
            "SG" -> { drawRect(Color(0xFFDC2945),size=Size(w,h/2)); drawRect(Color.White,Offset(0f,h/2),Size(w,h/2)); drawCircle(Color.White,h*.17f,Offset(w*.28f,h*.25f)); drawCircle(Color(0xFFDC2945),h*.14f,Offset(w*.32f,h*.22f)) }
            "KR" -> { drawRect(Color.White); drawCircle(Color(0xFFCD2E3A),h*.13f,Offset(w*.5f,h*.44f)); drawCircle(Color(0xFF0047A0),h*.13f,Offset(w*.5f,h*.56f)) }
            "AU" -> { drawRect(Color(0xFF244477)); drawRect(Color(0xFF244477),size=Size(w*.5f,h*.55f)); drawCircle(Color.White,h*.045f,Offset(w*.74f,h*.32f)); drawCircle(Color.White,h*.035f,Offset(w*.57f,h*.75f)); drawCircle(Color.White,h*.03f,Offset(w*.88f,h*.70f)) }
            "HK" -> { drawRect(Color(0xFFDE2910)); for(i in 0..4){ val a=i*Math.PI*2/5; drawCircle(Color.White,h*.07f,Offset(w*.5f+(h*.22f*kotlin.math.cos(a)).toFloat(),h*.5f+(h*.22f*kotlin.math.sin(a)).toFloat())) } }
        }
    }
}


/** Small location marker shown beside the detected server-country flag. */
@Composable
internal fun LocationPinGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier.size(17.dp)) {
        val w = size.width
        val h = size.height
        val pin = Path().apply {
            moveTo(w * 0.5f, h * 0.96f)
            cubicTo(w * 0.40f, h * 0.78f, w * 0.12f, h * 0.53f, w * 0.12f, h * 0.34f)
            cubicTo(w * 0.12f, h * 0.12f, w * 0.29f, h * 0.02f, w * 0.5f, h * 0.02f)
            cubicTo(w * 0.71f, h * 0.02f, w * 0.88f, h * 0.12f, w * 0.88f, h * 0.34f)
            cubicTo(w * 0.88f, h * 0.53f, w * 0.60f, h * 0.78f, w * 0.5f, h * 0.96f)
            close()
        }
        drawPath(pin, Color(0xFF8FD9FF))
        drawCircle(Color(0xFF10243A), radius = w * 0.13f, center = Offset(w * 0.5f, h * 0.34f))
    }
}
