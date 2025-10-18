package com.example.kalkulator_compose

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SimpleCalcUI()
        }
    }
}

@Composable
fun SimpleCalcUI() {
    var display by remember { mutableStateOf("") }
    var history by remember { mutableStateOf("") }
    val numList = remember { mutableStateListOf<Double>() }
    val opList = remember { mutableStateListOf<String>() }
    var newInput by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8F8F8))
            .padding(12.dp)
    ) {
        // Layar hasil
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color(0xFFEAEAEA), RoundedCornerShape(10.dp))
                .padding(20.dp),
            contentAlignment = Alignment.BottomEnd
        ) {
            Text(
                text = if (history.isEmpty()) display.ifEmpty { "0" } else "$history $display",
                fontSize = 34.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.Black,
                textAlign = TextAlign.End
            )
        }

        val btnLayout = listOf(
            listOf("C", "(", ")", "/"),
            listOf("7", "8", "9", "×"),
            listOf("4", "5", "6", "-"),
            listOf("1", "2", "3", "+"),
            listOf("0", ".", "=", "")
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            btnLayout.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    row.forEach { label ->
                        if (label.isNotEmpty()) {
                            CalcButton(label, Modifier.weight(1f)) {
                                handleCalcInput(
                                    label = label,
                                    numbers = numList,
                                    operators = opList,
                                    display = display,
                                    history = history,
                                    displayState = { display = it },
                                    historyState = { history = it },
                                    newInputState = { newInput = it },
                                    isNewInput = newInput
                                )
                            }
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CalcButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val bgColor = when (label) {
        "C" -> Color(0xFFFF5555)
        "=", "×", "+", "-", "/" -> Color(0xFF222831)
        else -> Color(0xFF393E46)
    }

    Button(
        onClick = onClick,
        modifier = modifier.height(75.dp),
        colors = ButtonDefaults.buttonColors(containerColor = bgColor),
        shape = RoundedCornerShape(14.dp)
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

// Fungsi logika kalkulator dipisah agar rapi dan aman dari crash
fun handleCalcInput(
    label: String,
    numbers: MutableList<Double>,
    operators: MutableList<String>,
    display: String,
    history: String,
    displayState: (String) -> Unit,
    historyState: (String) -> Unit,
    newInputState: (Boolean) -> Unit,
    isNewInput: Boolean
) {
    var newDisplay = display
    var newHistory = history

    fun getValue(s: String) = s.replace("(", "").replace(")", "").toDoubleOrNull()

    when (label) {
        in "0".."9", "." -> {
            if (isNewInput) {
                newDisplay = ""
                newInputState(false)
            }
            // prevent leading multiple dots
            if (label == "." && newDisplay.contains(".")) return
            newDisplay += label
        }

        "+", "-", "×", "/" -> {
            val value = getValue(newDisplay) ?: return
            numbers.add(value)
            operators.add(if (label == "×") "*" else label)
            newHistory = if (newHistory.isEmpty()) "${formatNumber(value)} $label" else "$newHistory $newDisplay $label"
            newDisplay = ""
            newInputState(true)
        }

        "=" -> {
            val value = getValue(newDisplay) ?: return
            numbers.add(value)

            val nums = numbers.toMutableList()
            val ops = operators.toMutableList()

            // handle * and / first
            var i = 0
            while (i < ops.size) {
                if (ops[i] == "*" || ops[i] == "/") {
                    val next = nums.getOrNull(i + 1) ?: return
                    val res = when (ops[i]) {
                        "*" -> nums[i] * next
                        "/" -> if (next != 0.0) nums[i] / next else Double.NaN
                        else -> Double.NaN
                    }
                    nums[i] = res
                    nums.removeAt(i + 1)
                    ops.removeAt(i)
                } else i++
            }

            if (nums.isEmpty()) {
                // nothing to compute
                displayState("")
                historyState("")
                numbers.clear()
                operators.clear()
                newInputState(true)
                return
            }

            var result = nums[0]
            for (j in ops.indices) {
                val next = nums.getOrNull(j + 1) ?: continue
                result = when (ops[j]) {
                    "+" -> result + next
                    "-" -> result - next
                    else -> result
                }
            }

            newDisplay = if (!result.isNaN() && result % 1 == 0.0) result.toInt().toString() else result.toString()

            numbers.clear()
            operators.clear()
            newHistory = ""
            newInputState(true)
        }

        "C" -> {
            newDisplay = ""
            newHistory = ""
            numbers.clear()
            operators.clear()
            newInputState(true)
        }

        "(", ")" -> {
            // simple parentheses acceptance (no evaluation precedence implemented)
            newDisplay += label
        }
    }

    displayState(newDisplay)
    historyState(newHistory)
}

fun formatNumber(value: Double): String {
    return if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
}
