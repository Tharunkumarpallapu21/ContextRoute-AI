package com.example.ui.profile

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import java.util.Locale

enum class AvatarGender {
    MALE,
    FEMALE
}

fun defaultAvatarGenderForName(fullName: String): AvatarGender {
    val cleanName = fullName.trim().lowercase(Locale.ENGLISH)
    if (cleanName.isBlank()) return AvatarGender.FEMALE

    val tokens = cleanName.split(Regex("[^a-zA-Z0-9]")).filter { it.isNotBlank() }
    if (tokens.isEmpty()) return AvatarGender.FEMALE

    val firstToken = tokens.first()

    val malePrefixes = setOf("mr", "mister", "sri", "shri", "master", "sir", "lord")
    val femalePrefixes = setOf("ms", "mrs", "miss", "smt", "shrimati", "lady", "madam")

    if (malePrefixes.contains(firstToken)) return AvatarGender.MALE
    if (femalePrefixes.contains(firstToken)) return AvatarGender.FEMALE

    val nameCandidate = if (tokens.size > 1 && (firstToken.length <= 3 || malePrefixes.contains(firstToken) || femalePrefixes.contains(firstToken))) {
        tokens[1]
    } else {
        firstToken
    }

    val maleNames = setOf(
        "tharun", "tarun", "arjun", "rahul", "karthik", "sai", "rohan", "vikram", "anil", "suresh",
        "ramesh", "krishna", "mahesh", "naresh", "praveen", "rajesh", "venkat", "ravi", "kiran", "ajay",
        "vijay", "nikhil", "varun", "aditya", "siddharth", "pranav", "abhishek", "harsha", "teja", "charan",
        "surya", "srikanth", "srinivas", "balaji", "senthil", "ganesh", "sanjay", "ashok", "deepak", "dinesh",
        "gowtham", "gautam", "hemanth", "jagadeesh", "karan", "manish", "naveen", "pavan", "pawan", "raghav",
        "raja", "ram", "rishi", "sachin", "satish", "shiva", "sumanth", "vamsi", "vasu", "vignesh",
        "vishnu", "yash", "alex", "john", "david", "michael", "robert", "james", "william", "daniel",
        "matthew", "joseph", "andrew", "mohammad", "mohammed", "ali", "ahmed", "hassan", "hussein", "omar",
        "ibrahim", "youssef", "mustafa", "paul", "peter", "mark", "steve", "steven", "chris", "brian",
        "kevin", "eric", "adam", "ryan", "jason", "justin", "brandon", "sam", "samuel", "tom", "thomas"
    )

    return if (maleNames.contains(nameCandidate)) {
        AvatarGender.MALE
    } else {
        AvatarGender.FEMALE
    }
}

@Composable
fun GenderAvatar(
    gender: AvatarGender,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val radius = minOf(w, h) / 2f

        val bgBrush = if (gender == AvatarGender.MALE) {
            Brush.linearGradient(listOf(Color(0xFF005BDB), Color(0xFF0D47A1)))
        } else {
            Brush.linearGradient(listOf(Color(0xFF438FFF), Color(0xFF092C64)))
        }
        drawCircle(brush = bgBrush, radius = radius, center = Offset(cx, cy))

        if (gender == AvatarGender.MALE) {
            val headRadius = radius * 0.32f
            val headCenterY = cy - radius * 0.18f
            drawCircle(
                color = Color(0xFFFFF0E0),
                radius = headRadius,
                center = Offset(cx, headCenterY)
            )
            val hairPath = Path().apply {
                moveTo(cx - headRadius * 1.05f, headCenterY - headRadius * 0.2f)
                cubicTo(
                    cx - headRadius * 0.8f, headCenterY - headRadius * 1.3f,
                    cx + headRadius * 0.8f, headCenterY - headRadius * 1.3f,
                    cx + headRadius * 1.05f, headCenterY - headRadius * 0.2f
                )
                lineTo(cx + headRadius * 0.7f, headCenterY - headRadius * 0.4f)
                lineTo(cx - headRadius * 0.7f, headCenterY - headRadius * 0.4f)
                close()
            }
            drawPath(path = hairPath, color = Color(0xFF2C1B18))

            val torsoPath = Path().apply {
                moveTo(cx - radius * 0.72f, cy + radius)
                cubicTo(
                    cx - radius * 0.60f, headCenterY + headRadius * 1.1f,
                    cx + radius * 0.60f, headCenterY + headRadius * 1.1f,
                    cx + radius * 0.72f, cy + radius
                )
                close()
            }
            drawPath(path = torsoPath, color = Color(0xFF0D233A))

            val collarPath = Path().apply {
                moveTo(cx - headRadius * 0.45f, headCenterY + headRadius * 0.9f)
                lineTo(cx, headCenterY + headRadius * 1.6f)
                lineTo(cx + headRadius * 0.45f, headCenterY + headRadius * 0.9f)
                close()
            }
            drawPath(path = collarPath, color = Color.White)
        } else {
            val backHairPath = Path().apply {
                moveTo(cx - radius * 0.48f, cy + radius * 0.5f)
                cubicTo(
                    cx - radius * 0.55f, cy - radius * 0.6f,
                    cx + radius * 0.55f, cy - radius * 0.6f,
                    cx + radius * 0.48f, cy + radius * 0.5f
                )
                lineTo(cx + radius * 0.35f, cy + radius)
                lineTo(cx - radius * 0.35f, cy + radius)
                close()
            }
            drawPath(path = backHairPath, color = Color(0xFF2C1B18))

            val headRadius = radius * 0.30f
            val headCenterY = cy - radius * 0.18f
            drawCircle(
                color = Color(0xFFFFF0E0),
                radius = headRadius,
                center = Offset(cx, headCenterY)
            )

            val frontHairPath = Path().apply {
                moveTo(cx - headRadius * 1.1f, headCenterY)
                cubicTo(
                    cx - headRadius * 0.8f, headCenterY - headRadius * 1.25f,
                    cx + headRadius * 0.8f, headCenterY - headRadius * 1.25f,
                    cx + headRadius * 1.1f, headCenterY
                )
                cubicTo(
                    cx + headRadius * 0.5f, headCenterY - headRadius * 0.3f,
                    cx - headRadius * 0.5f, headCenterY - headRadius * 0.3f,
                    cx - headRadius * 1.1f, headCenterY
                )
                close()
            }
            drawPath(path = frontHairPath, color = Color(0xFF2C1B18))

            val torsoPath = Path().apply {
                moveTo(cx - radius * 0.68f, cy + radius)
                cubicTo(
                    cx - radius * 0.52f, headCenterY + headRadius * 1.1f,
                    cx + radius * 0.52f, headCenterY + headRadius * 1.1f,
                    cx + radius * 0.68f, cy + radius
                )
                close()
            }
            drawPath(path = torsoPath, color = Color(0xFF1254B5))
        }
    }
}
