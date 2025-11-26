package com.example.paidal_stepcounterapp

import android.R.attr.icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.paidal_stepcounterapp.RoomDB.AchievementEntity
import com.example.paidal_stepcounterapp.RoomDB.StepEntity
import com.example.paidal_stepcounterapp.dataModels.Achievement
import com.example.paidal_stepcounterapp.dataModels.AchievementCategory
import com.example.paidal_stepcounterapp.dataModels.DayData
import com.example.paidal_stepcounterapp.dataModels.Rarity
import com.example.paidal_stepcounterapp.dataModels.Tab
import kotlin.collections.filter

@Composable
fun EcoStepsApp(
    steps: Int,
    distance: Double,
    calories: Int,
    co2Saved: Double,
    currentStreak: Int,
    greenPoints: Int,
    totalTreesPlanted: Int,
    weeklyData: List<StepEntity>,
    achievements: List<AchievementEntity>
) {
    var selectedTab by remember { mutableStateOf(Tab.TODAY) }
    var selectedCategory by remember { mutableStateOf(AchievementCategory.ALL) }

    // Animated steps counter
    val animatedSteps by animateIntAsState(
        targetValue = steps,
        animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
        label = "steps"
    )

    // Convert StepEntity to DayData for weekly chart
    val weeklyDayData = remember(weeklyData) {
        val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        if (weeklyData.isEmpty()) {
            days.map { DayData(it, 0) }
        } else {
            weeklyData.takeLast(7).mapIndexed { index, entity ->
                DayData(
                    day = days.getOrNull(index) ?: "Day",
                    steps = entity.steps,
                    goal = 10000
                )
            }
        }
    }

    // Convert AchievementEntity to Achievement UI model
    val uiAchievements = remember(achievements) {
        achievements.map { entity ->
            Achievement(
                id = entity.id,
                category = try {
                    AchievementCategory.valueOf(entity.category)
                } catch (e: Exception) {
                    AchievementCategory.DAILY
                },
                name = entity.name,
                description = entity.description,
                reward = entity.reward,
                icon = getIconForAchievement(entity.id),
                colorStart = getColorForAchievement(entity.id).first,
                colorEnd = getColorForAchievement(entity.id).second,
                unlocked = entity.unlocked,
                progress = entity.progress,
                rarity = try {
                    Rarity.valueOf(entity.rarity)
                } catch (e: Exception) {
                    Rarity.COMMON
                },
                motivation = if (entity.id == 4) "You're halfway to planting trees!" else null,
                certificate = if (entity.id == 5) "Eco Champion of the Month" else null
            )
        }
    }

    val filteredAchievements = if (selectedCategory == AchievementCategory.ALL) {
        uiAchievements
    } else {
        uiAchievements.filter { it.category == selectedCategory }
    }

    val unlockedCount = achievements.count { it.unlocked }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF064E3B),
                        Color(0xFF0F172A),
                        Color(0xFF020617)
                    )
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // Header
            item {
                HeaderSection(greenPoints)
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Step Counter Card
            item {
                StepCounterCard(animatedSteps, steps)
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Stats Grid
            item {
                StatsGrid(totalTreesPlanted, currentStreak, co2Saved.toFloat(), unlockedCount, achievements.size)
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Tabs
            item {
                TabSection(selectedTab) { selectedTab = it }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Content based on selected tab
            when (selectedTab) {
                Tab.TODAY -> {
                    item {
                        TodaySection(steps, distance, calories)
                    }
                }
                Tab.WEEKLY -> {
                    item {
                        WeeklySection(weeklyDayData)
                    }
                }
                Tab.ACHIEVEMENTS -> {
                    item {
                        CategoryFilters(selectedCategory) { selectedCategory = it }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                    items(filteredAchievements) { achievement ->
                        AchievementCard(achievement)
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }

            // Footer
            item {
                Spacer(modifier = Modifier.height(16.dp))
                FooterSection(totalTreesPlanted)
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
fun HeaderSection(greenPoints: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFF10B981), Color(0xFF059669))
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.directionwalk),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }
            Column {
                Text(
                    text = "EcoSteps",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF10B981)
                )
                Text(
                    text = "Every Step Plants Trees 🌱",
                    fontSize = 12.sp,
                    color = Color(0xFF6EE7B7)
                )
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "Green Points",
                fontSize = 12.sp,
                color = Color(0xFF6EE7B7)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.star_rate),
                    contentDescription = null,
                    tint = Color(0xFF10B981),
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = greenPoints.toString(),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF10B981)
                )
            }
        }
    }
}

@Composable
fun StepCounterCard(animatedSteps: Int, actualSteps: Int) {
    val dailyGoal = 10000
    val progress = (actualSteps.toFloat() / dailyGoal * 100).coerceAtMost(100f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF064E3B).copy(alpha = 0.5f)
        ),
        border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.3f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = String.format("%,d", animatedSteps),
                    fontSize = 56.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF10B981),
                    letterSpacing = 2.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "steps today",
                    fontSize = 18.sp,
                    color = Color(0xFF6EE7B7)
                )
                Spacer(modifier = Modifier.height(24.dp))

                // Progress Bar
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF1E293B).copy(alpha = 0.7f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(progress / 100f)
                                .background(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            Color(0xFF10B981),
                                            Color(0xFF34D399),
                                            Color(0xFF84CC16)
                                        )
                                    ),
                                    shape = RoundedCornerShape(14.dp)
                                )
                        )
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${progress.toInt()}% Complete",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("0", fontSize = 12.sp, color = Color(0xFF6EE7B7))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.fitness_center),
                                contentDescription = null,
                                tint = Color(0xFF6EE7B7),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                "Goal: ${String.format("%,d", dailyGoal)}",
                                fontSize = 12.sp,
                                color = Color(0xFF6EE7B7)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatsGrid(trees: Int, streak: Int, co2: Float, unlockedCount: Int, totalAchievements: Int) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatCard(
                icon = painterResource(R.drawable.park),
                value = trees.toString(),
                label = "Trees Planted",
                colorStart = Color(0xFF10B981),
                colorEnd = Color(0xFF059669),
                modifier = Modifier.weight(1f)
            )
            StatCard(
                icon = painterResource(R.drawable.localfire),
                value = "$streak",
                label = "Day Streak",
                colorStart = Color(0xFFF97316),
                colorEnd = Color(0xFFDC2626),
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatCard(
                icon = painterResource(R.drawable.air),
                value = String.format("%.1f kg", co2),
                label = "CO₂ Saved",
                colorStart = Color(0xFF3B82F6),
                colorEnd = Color(0xFF06B6D4),
                modifier = Modifier.weight(1f)
            )
            StatCard(
                icon = painterResource(R.drawable.emoji_events),
                value = "$unlockedCount/$totalAchievements",
                label = "Achievements",
                colorStart = Color(0xFF9333EA),
                colorEnd = Color(0xFFEC4899),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun StatCard(
    icon: Painter,
    value: String,
    label: String,
    colorStart: Color,
    colorEnd: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.height(100.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = colorStart.copy(alpha = 0.2f)
        ),
        border = BorderStroke(1.dp, colorStart.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                painter = icon,
                contentDescription = null,
                tint = colorStart,
                modifier = Modifier.size(28.dp)
            )
            Column {
                Text(
                    text = value,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorStart
                )
                Text(
                    text = label,
                    fontSize = 10.sp,
                    color = colorStart.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
fun TabSection(selectedTab: Tab, onTabSelected: (Tab) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1E293B).copy(alpha = 0.6f)
        ),
        border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.2f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Tab.values().forEach { tab ->
                TabButton(
                    text = tab.name.lowercase().replaceFirstChar { it.uppercase() },
                    selected = selectedTab == tab,
                    onClick = { onTabSelected(tab) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun TabButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) Color(0xFF10B981) else Color.Transparent,
            contentColor = if (selected) Color.White else Color(0xFF6EE7B7)
        ),
        elevation = if (selected) ButtonDefaults.buttonElevation(4.dp) else ButtonDefaults.buttonElevation(0.dp)
    ) {
        Text(
            text = text,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp
        )
    }
}

@Composable
fun TodaySection(steps: Int, distance: Double, calories: Int) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1E293B).copy(alpha = 0.5f)
        ),
        border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.2f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.star_rate),
                    contentDescription = null,
                    tint = Color(0xFFFBBF24),
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    "Today's Progress & Next Goals",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            Spacer(modifier = Modifier.height(16.dp))

            // Goal Status
            if (steps >= 10000) {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF10B981).copy(alpha = 0.2f)
                    ),
                    border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "✅ Daily Goal Achieved!",
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF6EE7B7)
                            )
                            Text("🎉", fontSize = 24.sp)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Amazing! You've walked ${String.format("%,d", steps)} steps today!",
                            fontSize = 13.sp,
                            color = Color(0xFF6EE7B7).copy(alpha = 0.8f)
                        )
                    }
                }
            } else {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF1E293B).copy(alpha = 0.5f)
                    ),
                    border = BorderStroke(1.dp, Color(0xFF475569).copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text(
                            "Keep going! ${10000 - steps} steps to reach your goal!",
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Stats Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF1E293B).copy(alpha = 0.5f)
                    ),
                    border = BorderStroke(1.dp, Color(0xFF475569).copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.straighten),
                            contentDescription = null,
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Distance",
                            fontSize = 11.sp,
                            color = Color(0xFF9CA3AF)
                        )
                        Text(
                            String.format("%.2f km", distance),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF10B981)
                        )
                    }
                }
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF1E293B).copy(alpha = 0.5f)
                    ),
                    border = BorderStroke(1.dp, Color(0xFF475569).copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.localfire),
                            contentDescription = null,
                            tint = Color(0xFFF97316),
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Calories",
                            fontSize = 11.sp,
                            color = Color(0xFF9CA3AF)
                        )
                        Text(
                            "$calories kcal",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF97316)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WeeklySection(weeklyData: List<DayData>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1E293B).copy(alpha = 0.5f)
        ),
        border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.2f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.calender_month),
                    contentDescription = null,
                    tint = Color(0xFF10B981),
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    "This Week's Journey",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            Spacer(modifier = Modifier.height(20.dp))

            // Chart
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom
            ) {
                weeklyData.forEach { day ->
                    WeeklyBar(day)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Summary
            val goalMetDays = weeklyData.count { it.steps >= it.goal }
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF10B981).copy(alpha = 0.1f)
                ),
                border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.3f))
            ) {
                Text(
                    text = "$goalMetDays out of ${weeklyData.size} days goal achieved this week! Keep it up! 🌟",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    textAlign = TextAlign.Center,
                    color = Color(0xFF6EE7B7),
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
fun WeeklyBar(day: DayData) {
    val maxSteps = 15000
    val heightFraction = (day.steps.toFloat() / maxSteps).coerceAtMost(1f)
    val isGoalMet = day.steps >= day.goal

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (isGoalMet) {
            Text("✓", color = Color(0xFF10B981), fontSize = 16.sp)
        } else {
            Spacer(modifier = Modifier.height(20.dp))
        }
        Box(
            modifier = Modifier
                .width(32.dp)
                .height(180.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(heightFraction)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = if (isGoalMet) {
                                listOf(Color(0xFF10B981), Color(0xFF34D399))
                            } else {
                                listOf(Color(0xFF475569), Color(0xFF64748B))
                            }
                        ),
                        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
                    )
            )
        }
        Text(
            text = day.day,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF6EE7B7)
        )
    }
}

@Composable
fun CategoryFilters(
    selectedCategory: AchievementCategory,
    onCategorySelected: (AchievementCategory) -> Unit
) {
    val categories = listOf(
        AchievementCategory.ALL to painterResource(R.drawable.emoji_events),
        AchievementCategory.DAILY to painterResource(R.drawable.star_rate),
        AchievementCategory.MONTHLY to painterResource(R.drawable.calender_month),
        AchievementCategory.LONGTERM to painterResource(R.drawable.workspace_premium),
        AchievementCategory.CO2 to painterResource(R.drawable.air),
        AchievementCategory.SPECIAL to painterResource(R.drawable.cards_giftcard),
        AchievementCategory.GAMIFIED to painterResource(R.drawable.sports_esports)
    )

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 4.dp)
    ) {
        items(categories) { (category, icon) ->
            FilterChip(
                selected = selectedCategory == category,
                onClick = { onCategorySelected(category) },
                label = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = icon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            category.name.lowercase().replaceFirstChar { it.uppercase() },
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Color(0xFF10B981),
                    selectedLabelColor = Color.White,
                    containerColor = Color(0xFF1E293B).copy(alpha = 0.6f),
                    labelColor = Color(0xFF6EE7B7)
                ),
                border = FilterChipDefaults.filterChipBorder(
                    borderColor = if (selectedCategory == category) Color.Transparent else Color(0xFF10B981).copy(alpha = 0.3f),
                    selectedBorderColor = Color.Transparent,
                    selected = false,
                    enabled = false
                )
            )
        }
    }
}

@Composable
fun AchievementCard(achievement: Achievement) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (achievement.unlocked) {
                Color(0xFF1E293B).copy(alpha = 0.7f)
            } else {
                Color(0xFF1E293B).copy(alpha = 0.5f)
            }
        ),
        border = BorderStroke(
            1.dp,
            if (achievement.unlocked) {
                achievement.colorStart.copy(alpha = 0.4f)
            } else {
                Color(0xFF475569).copy(alpha = 0.3f)
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Icon Box
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(achievement.colorStart, achievement.colorEnd)
                        ),
                        shape = RoundedCornerShape(16.dp),
                        alpha = if (achievement.unlocked) 1f else 0.4f
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = achievement.icon),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
                if (achievement.unlocked) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 6.dp, y = (-6).dp)
                            .size(20.dp)
                            .background(Color(0xFF10B981), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("✓", color = Color.White, fontSize = 12.sp)
                    }
                }
            }

            // Content
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column {
                        Text(
                            text = achievement.name,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = achievement.rarity.name,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = achievement.rarity.color
                        )
                    }
                }

                Text(
                    text = achievement.description,
                    fontSize = 13.sp,
                    color = Color(0xFF6EE7B7),
                    lineHeight = 18.sp
                )

                Card(
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF10B981).copy(alpha = 0.2f)
                    ),
                    border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.3f))
                ) {
                    Text(
                        text = "🎁 ${achievement.reward}",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF10B981)
                    )
                }

                achievement.motivation?.let { motivation ->
                    Text(
                        text = "\"$motivation\"",
                        fontSize = 11.sp,
                        color = Color(0xFFFBBF24),
                        fontStyle = FontStyle.Italic
                    )
                }

                if (!achievement.unlocked) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LinearProgressIndicator(
                            progress = achievement.progress / 100f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = achievement.colorStart,
                            trackColor = Color(0xFF475569).copy(alpha = 0.7f)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "${achievement.progress}% complete",
                                fontSize = 11.sp,
                                color = Color(0xFF6EE7B7)
                            )
                            Text(
                                "Keep going!",
                                fontSize = 11.sp,
                                color = Color(0xFF9CA3AF)
                            )
                        }
                    }
                }

                achievement.certificate?.let { cert ->
                    if (achievement.unlocked) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.cards_giftcard),
                                contentDescription = null,
                                tint = Color(0xFFA78BFA),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                "Certificate: $cert",
                                fontSize = 11.sp,
                                color = Color(0xFFA78BFA)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FooterSection(totalTreesPlanted: Int) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF064E3B).copy(alpha = 0.3f)
        ),
        border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "🌍 $totalTreesPlanted trees planted by your community today!",
                fontSize = 16.sp,
                color = Color(0xFF6EE7B7),
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Every step you take helps fight climate change. Keep walking! 💚",
                fontSize = 13.sp,
                color = Color(0xFF6EE7B7).copy(alpha = 0.8f),
                textAlign = TextAlign.Center
            )
        }
    }
}

fun getColorForAchievement(id: Int): Pair<Color, Color> {
    return when (id) {
        1 -> Pair(Color(0xFF34D399), Color(0xFF10B981))
        2 -> Pair(Color(0xFF60A5FA), Color(0xFF3B82F6))
        3 -> Pair(Color(0xFF84CC16), Color(0xFF65A30D))
        4 -> Pair(Color(0xFFFBBF24), Color(0xFFF59E0B))
        5 -> Pair(Color(0xFFFBBF24), Color(0xFFD97706))
        6 -> Pair(Color(0xFF10B981), Color(0xFF14B8A6))
        7 -> Pair(Color(0xFF22C55E), Color(0xFF059669))
        8 -> Pair(Color(0xFF3B82F6), Color(0xFF8B5CF6))
        9 -> Pair(Color(0xFFF97316), Color(0xFFDC2626))
        10 -> Pair(Color(0xFFD1D5DB), Color(0xFF64748B))
        11 -> Pair(Color(0xFFFBBF24), Color(0xFFEAB308))
        12 -> Pair(Color(0xFF06B6D4), Color(0xFF3B82F6))
        13 -> Pair(Color(0xFF22C55E), Color(0xFF84CC16))
        14 -> Pair(Color(0xFF14B8A6), Color(0xFF06B6D4))
        15 -> Pair(Color(0xFFEC4899), Color(0xFFF43F5E))
        else -> Pair(Color(0xFF10B981), Color(0xFF059669))
    }
}

fun getIconForAchievement(id: Int): Int {
    return when (id) {
        1 -> R.drawable.baseline_energy_savings_leaf_24
        2 -> R.drawable.star_rate
        3 -> R.drawable.park
        4 -> R.drawable.shield
        5 -> R.drawable.workspace_premium
        6 -> R.drawable.park
        7 -> R.drawable.forest
        8 -> R.drawable.baseline_public_24
        9 -> R.drawable.air
        10 -> R.drawable.air
        11 -> R.drawable.air
        12 -> R.drawable.baseline_public_24
        13 -> R.drawable.directionwalk
        14 -> R.drawable.park
        15 -> R.drawable.group
        else -> R.drawable.emoji_events
    } as Int
}