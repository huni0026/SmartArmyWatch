package com.platformforge.tiger.presentation.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.platformforge.tiger.presentation.theme.TigerColors
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ScheduleCard(
    title: String,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    scheduleType: String? = null,
    requestDateTime: LocalDateTime? = null,
    scheduleDateTime: LocalDateTime? = null,
    interviewerName: String? = null,
    interviewLocation: String? = null,
    noScheduleMessage: String = "일정이 없습니다.",
    showConfirmButton: Boolean = false,
    isConfirmed: Boolean = false,
    onConfirmClick: () -> Unit = {},
    isConfirming: Boolean = false
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                TigerColors.primary,
                RoundedCornerShape(8.dp)
            )
            .padding(16.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.W600,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            when {
                isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp))
                    }
                }

                errorMessage != null -> {
                    Text(
                        text = errorMessage,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                requestDateTime != null || scheduleDateTime != null -> {
                    // 면담 종류 표시
                    scheduleType?.let { type ->
                        Text(
                            text = type,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.W500,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }

                    // 신청일자 표시 (requestDateTime이 있을 때만)
                    requestDateTime?.let { reqDt ->
                        Text(
                            text = "신청일자",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.W600,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                        Text(
                            text = reqDt.format(
                                DateTimeFormatter.ofPattern(
                                    "yyyy년 MM월 dd일 (E) HH시 mm분",
                                    Locale.KOREAN
                                )
                            ),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.W500,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }

                    // 예약일자 표시 (scheduleDateTime이 있을 때만)
                    scheduleDateTime?.let { schdDt ->
                        Text(
                            text = "예약일자",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.W600,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                        Text(
                            text = schdDt.format(
                                DateTimeFormatter.ofPattern(
                                    "yyyy년 MM월 dd일 (E) HH시 mm분",
                                    Locale.KOREAN
                                )
                            ),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.W500,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }

                    // 면담자 표시 (interviewerName이 있고 비어있지 않을 때만)
                    interviewerName?.let { name ->
                        if (name.isNotEmpty()) {
                            Text(
                                text = "면담자: $name",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.W500,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // 면담 장소 표시 (interviewLocation이 있고 비어있지 않을 때만)
                    interviewLocation?.let { location ->
                        if (location.isNotEmpty()) {
                            Text(
                                text = "장소: $location",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.W500,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }

                    // 일정 확인 버튼 또는 확인 완료 텍스트
                    if (showConfirmButton) {
                        Spacer(modifier = Modifier.height(8.dp))

                        if (isConfirmed) {
                            Text(
                                text = "확인 완료",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.W500,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Button(
                                onClick = onConfirmClick,
                                enabled = !isConfirming,
                                modifier = Modifier.height(32.dp),
                                colors = ButtonDefaults.buttonColors()
                            ) {
                                if (isConfirming) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Text(
                                        text = "일정 확인",
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }

                noScheduleMessage.isNotEmpty() -> {
                    Text(
                        text = noScheduleMessage,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.W500,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}