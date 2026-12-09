/*
 * Copyright (c) 2025-2026, @xiaoye-kotlin (@海蓝色的咕咕鸽). All Rights Reserved.
 * Author: xiaoye-kotlin@163.com (Github: https://github.com/xiaoye-kotlin) and Brainspark (previously RenegadeCreation)
 * Repository: https://github.com/xiaoye-kotlin/Kewu
 */

package com.kewu.app.components

import android.util.Log
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import com.kewu.app.kewuui.coui.Card
import com.kewu.app.kewuui.coui.Icon
import io.github.suqi8.coui.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.ImageLoader
import coil3.compose.AsyncImage
import com.kewu.app.R
import com.kewu.app.entity.ChaoxingCourseEntity
import com.kewu.app.ui.theme.getLowAttentionGrayColor
import com.kewu.app.utilities.isDevelopedMode

@Composable
fun CourseInfoColumnCard(
    course: ChaoxingCourseEntity,
    imageLoader: ImageLoader,
    modifier: Modifier = Modifier,
    mergedCount: Int = 1,
    mergedClassIds: List<Int>? = null,
    onPreferredResort: (Boolean) -> Unit,
    onClick: () -> Unit,
) {
    // kewu 同款 coui 白卡（原来是蓝色实心 Button，视觉完全不符合 kewu 风格）
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .then(modifier)
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start,
                modifier = Modifier.fillMaxWidth()
            ) {
                AsyncImage(
                    remember(course) { course.imageUrl.replace("http://", "https://") },
                    imageLoader = imageLoader,
                    contentScale = ContentScale.FillHeight,
                    contentDescription = null,
                    modifier = Modifier
                        .size(55.dp)
                        .clip(
                            RoundedCornerShape(3.dp)
                        ),
                    onError = {
                        Log.w("CourseInfoColumnCard", "Error loading image: ${it.result}")
                    }
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(horizontalAlignment = Alignment.Start, modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            remember(course) { course.courseName.replace("\n", "") },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (mergedCount > 1) {
                            Text(
                                "(x$mergedCount)",
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                color = getLowAttentionGrayColor(),
                                modifier = Modifier.padding(start = 2.dp)
                            )
                        }
                    }
                    if (!course.teacherName.isNullOrBlank()) {
                        Text(
                            remember(course) { course.teacherName.replace("\n", "") },
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!course.schools.isNullOrBlank()) {
                        Text(
                            remember(course) { course.schools.replace("\n", "") },
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                val animTint by animateColorAsState(
                    targetValue = if (course.isPreferred.value) {
                        Color.Yellow
                    } else {
                        Color.Gray
                    }
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    painterResource(R.drawable.ic_star_fill),
                    null,
                    tint = animTint,
                    modifier = Modifier.clickable {
                        course.isPreferred.value = !course.isPreferred.value
                        onPreferredResort(course.isPreferred.value)
                    })
            }
            if (isDevelopedMode)
                Text(
                    remember(course, mergedClassIds) {
                        if (mergedClassIds != null && mergedClassIds.size > 1) {
                            "classId: [${mergedClassIds.joinToString(", ")}], courseId：${course.courseId}"
                        } else {
                            "classId: ${course.classId}, courseId：${course.courseId}"
                        }
                    },
                    fontSize = 10.sp,
                    lineHeight = 10.sp,
                    color = Color.Gray,
                    modifier = Modifier.padding(top = 4.dp)
                )

        }
    }
    Spacer(modifier = Modifier.height(8.dp))
}