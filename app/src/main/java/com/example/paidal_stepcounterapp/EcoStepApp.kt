package com.example.paidal_stepcounterapp

import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.paidal_stepcounterapp.RoomDB.AchievementEntity
import com.example.paidal_stepcounterapp.RoomDB.StepEntity
import com.example.paidal_stepcounterapp.dataModels.*
import com.example.paidal_stepcounterapp.viewModel.StepViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asFlow

@Composable
fun EcoStepsApp(
    todaySteps: StateFlow<Int>,
    distance: StateFlow<Double>,
    calories: StateFlow<Int>,
    co2Saved: StateFlow<Double>,
    currentStreak: StateFlow<Int>,
    greenPoints: StateFlow<Int>,
    totalTreesPlanted: StateFlow<Int>,
    weeklyDataFlow: StateFlow<List<StepEntity>>,
    achievementsFlow: StateFlow<List<AchievementEntity>>
) {

    val context = LocalContext.current
    // Collect all flows as state
    val steps by todaySteps.collectAsState()
    val dist by distance.collectAsState()
    val cals by calories.collectAsState()
    val co2 by co2Saved.collectAsState()
    val streak by currentStreak.collectAsState()
    val points by greenPoints.collectAsState()
    val trees by totalTreesPlanted.collectAsState()
    val weeklyData by weeklyDataFlow.collectAsState()
    val achievements by achievementsFlow.collectAsState()
    val walkTime = remember(steps) {
        steps / 100  // 100 steps per minute
    }
    var selectedTab by remember { mutableStateOf(Tab.TODAY) }
    var selectedCategory by remember { mutableStateOf(AchievementCategory.ALL) }
    var selectedAchievement by remember { mutableStateOf<Achievement?>(null) }

    val currentDate = DateUtils.getCurrentDate()
    // Animated step counter
    val animatedSteps by animateIntAsState(
        targetValue = steps,
        animationSpec = tween(1000, easing = FastOutSlowInEasing),
        label = "steps"
    )

    // Convert DB achievements → UI model
    val uiAchievements = remember(achievements) {
        achievements.map { entity ->
            Achievement(
                id = entity.id,
                category = try { AchievementCategory.valueOf(entity.category) } catch (e: Exception) { AchievementCategory.DAILY },
                name = entity.name,
                description = entity.description,
                reward = entity.reward,
                icon = getIconForAchievement(entity.id),
                colorStart = getColorForAchievement(entity.id).first,
                colorEnd = getColorForAchievement(entity.id).second,
                unlocked = entity.unlocked,
                progress = entity.progress,
                rarity = try { Rarity.valueOf(entity.rarity) } catch (e: Exception) { Rarity.COMMON },
                motivation = if (entity.id == 4) "You're halfway to planting trees!" else null,
                certificate = if (entity.id == 5) "Eco Champion of the Month" else null,
                impacts = getImpactsForAchievement(entity.id)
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
                    colors = listOf(Color(0xFF064E3B), Color(0xFF0F172A), Color(0xFF020617))
                )
            )
            .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding())
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            item {
                HeaderSection(greenPoints = points)
            }

            // Main Step Card
            item {
                StepCounterCard(animatedSteps = animatedSteps, actualSteps = steps)
            }

            // Stats Grid
            item {
                StatsGrid(
                    walkTime = walkTime,
                    streak = streak,
                    co2 = co2.toFloat(),
                    unlockedCount = unlockedCount,
                    totalAchievements = achievements.size
                )
            }

            // Tabs
            item {
                TabSection(selectedTab = selectedTab) { selectedTab = it }
            }

            // Tab Content
            when (selectedTab) {
                Tab.TODAY -> {
                    item {
                        TodaySection(steps = steps, distance = dist, calories = cals)
                    }
                }
                Tab.WEEKLY -> {
                    item {
                        WeeklySection(weeklyDataFlow = weeklyDataFlow, todaySteps = todaySteps)
                    }
                }
                Tab.GOALS -> {
                    item {
                        CategoryFilters(selectedCategory = selectedCategory) { selectedCategory = it }
                    }
                    items(filteredAchievements) { achievement ->
                        AchievementCard(achievement = achievement,
                            onClick = { selectedAchievement = achievement }
                        )
                    }
                }
            }
            // Footer
            item {
                FooterSection(totalTreesPlanted = trees)
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
        selectedAchievement?.let { achievement ->
            AchievementDetailsModal(
                achievement = achievement,
                onDismiss = { selectedAchievement = null }
            )
        }
    }
}

@Composable
fun HeaderSection(greenPoints: Int) {
    val context = LocalContext.current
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
                    text = "Paidal",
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
        Column(horizontalAlignment = Alignment.End,
            modifier = Modifier
                .clickable(
                    indication = null, // Removes ripple effect if you don't want it
                    interactionSource = remember { MutableInteractionSource() }
                ) {
                    Toast.makeText(
                        context,
                        "Green Points doesn't have any use for now!!",
                        Toast.LENGTH_SHORT
                    ).show()
                }) {
            Text(
                text = "Green Points",
                fontSize = 12.sp,
                color = Color(0xFF6EE7B7),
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
    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    val cardHeight = (screenHeight * 0.25f).coerceIn(220.dp, 280.dp)
    Card(
        modifier = Modifier
            .fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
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
                        horizontalArrangement = Arrangement.End
                    ) {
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
fun StatsGrid(walkTime: Int, streak: Int, co2: Float, unlockedCount: Int, totalAchievements: Int) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatCard(
                icon = painterResource(R.drawable.walk),
                value = walkTime.toString(),
                label = "Minutes Walked",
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
fun WeeklySection(weeklyDataFlow: StateFlow<List<StepEntity>>,todaySteps: StateFlow<Int>) {
    val weeklyEntities by weeklyDataFlow.collectAsState(initial = emptyList())
    val liveTodaySteps by todaySteps.collectAsState()  // Real-time steps from service
    var selectedDay by remember { mutableStateOf<DayData?>(null) }

    // Build last 7 days data (oldest → newest for left-to-right)
    val last7DaysData = remember(weeklyEntities,liveTodaySteps) {
        val today = java.time.LocalDate.now()
        val todayStr = today.toString()

        (0..6).map { daysAgo ->
            val date = today.minusDays(daysAgo.toLong())
            val dateStr = date.toString()
            val entity = weeklyEntities.find { it.date == dateStr }

            val shortDayName = date.dayOfWeek
                .getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.getDefault())
                .replaceFirstChar { it.uppercase() }

            val dayOfMonth = date.dayOfMonth
            val actualSteps = if (dateStr == todayStr) {
                liveTodaySteps
            } else {
                entity?.steps ?: 0
            }

            DayData(
                day = shortDayName,
                steps = actualSteps,
                goal = 10000,
                date = date,
                dayOfMonth = dayOfMonth
            )
        }.reversed() // oldest first
    }

    // Stats (unchanged)
    val goalMetDays = last7DaysData.count { it.steps >= it.goal }
    val totalSteps = last7DaysData.sumOf { it.steps }
    val avgSteps = if (last7DaysData.isNotEmpty()) totalSteps / last7DaysData.size else 0

    // Header date range (unchanged)
    val weekStart = last7DaysData.firstOrNull()?.date ?: java.time.LocalDate.now()
    val weekEnd = last7DaysData.lastOrNull()?.date ?: java.time.LocalDate.now()
    val weekMaxSteps = last7DaysData.maxOf { it.steps }.coerceAtLeast(10000)
    val headerText = remember(weekStart, weekEnd) {
        val formatter = java.time.format.DateTimeFormatter.ofPattern("MMM d")
        val startStr = weekStart.format(formatter)
        val endStr = weekEnd.format(formatter)
        if (weekStart.month != weekEnd.month) {
            "$startStr – ${weekEnd.format(java.time.format.DateTimeFormatter.ofPattern("MMM d, yyyy"))}"
        } else {
            "$startStr – ${weekEnd.format(java.time.format.DateTimeFormatter.ofPattern("d, yyyy"))}"
        }
    }
    val configuration = LocalConfiguration.current
    val chartHeight = (configuration.screenHeightDp.dp * 0.35f).coerceIn(250.dp, 350.dp)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B).copy(alpha = 0.5f)),
        border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.2f))
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            // Header (unchanged)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(R.drawable.calender_month),
                    contentDescription = null,
                    tint = Color(0xFF10B981),
                    modifier = Modifier.size(28.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("This Week", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(headerText, fontSize = 13.sp, color = Color(0xFF6EE7B7))
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Horizontally Scrollable Bar Chart with PERFECT SYNC
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.2f)),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
            ) {
                Column(modifier = Modifier.height(chartHeight)) {
                    // Single LazyRow containing both bars and labels
                    LazyRow(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        items(last7DaysData) { day ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                                modifier = Modifier.clickable { selectedDay = day }
                            ) {
                                // Bar
                                WeeklyBarGlass(day = day, weekMaxSteps = weekMaxSteps)

                                Spacer(modifier = Modifier.height(16.dp))

                                // Labels
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = day.day,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF6EE7B7)
                                    )
                                    Text(
                                        text = day.dayOfMonth.toString(),
                                        fontSize = 11.sp,
                                        color = Color(0xFF9CA3AF)
                                    )
                                    // Show month only at month change
                                    val showMonth = day == last7DaysData.first() ||
                                            day.date!!.month != last7DaysData[last7DaysData.indexOf(day) - 1].date!!.month
                                    if (showMonth) {
                                        Text(
                                            text = day.date!!.month.getDisplayName(
                                                java.time.format.TextStyle.SHORT,
                                                java.util.Locale.getDefault()
                                            ).uppercase(),
                                            fontSize = 10.sp,
                                            color = Color(0xFF10B981),
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(top = 4.dp)
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.height(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Rest of the section (stats, motivation) remains unchanged...
            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatCardSmall(value = "$goalMetDays/7", label = "Goals Met", color = Color(0xFF10B981))
                StatCardSmall(value = "${(totalSteps / 1000)}k", label = "Total Steps", color = Color(0xFFF97316))
                StatCardSmall(value = "${(avgSteps / 1000)}k", label = "Avg Daily", color = Color(0xFF3B82F6))
            }

            Spacer(modifier = Modifier.height(16.dp))

            val motivationText = when {
                goalMetDays >= 6 -> "Incredible! Almost a perfect week! 🔥"
                goalMetDays >= 5 -> "Amazing! $goalMetDays out of 7 days crushed! 🌟"
                goalMetDays >= 3 -> "Great effort! $goalMetDays goals met — keep pushing! 💪"
                else -> "Every step counts! Let's make next week even better! 🌱"
            }

            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (goalMetDays >= 5) Color(0xFF10B981).copy(alpha = 0.15f)
                    else Color(0xFF1E293B).copy(alpha = 0.4f)
                ),
                border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.3f))
            ) {
                Text(
                    text = motivationText,
                    modifier = Modifier.padding(16.dp),
                    textAlign = TextAlign.Center,
                    color = Color(0xFF6EE7B7),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
            }
        }
    }

    // Day Details Modal
    selectedDay?.let { day ->
        DayDetailsModal(
            day = day,
            onDismiss = { selectedDay = null }
        )
    }
}

// Helper composable for small stat cards
@Composable
fun StatCardSmall(value: String, label: String, color: Color) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.05f)),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = color)
            Text(text = label, fontSize = 11.sp, color = Color(0xFF6EE7B7))
        }
    }
}

@Composable
fun WeeklyBarGlass(day: DayData,weekMaxSteps:Int) {
    val maxSteps = (weekMaxSteps * 1.2f).toInt().coerceAtLeast(15000)
    val heightPercent = (day.steps.toFloat() / maxSteps.coerceAtLeast(1) * 100).coerceAtMost(100f)
    val isGoalMet = day.steps >= day.goal

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom,
        modifier = Modifier.width(40.dp)
    ) {
        // Achievement Badge
        if (isGoalMet) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFF10B981), Color(0xFF059669))
                        ),
                        shape = CircleShape
                    )
                    .then(
                        Modifier.offset(y = 4.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.emoji_events),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        } else {
            Spacer(modifier = Modifier.height(28.dp))
        }

        // Bar Container
        Box(
            modifier = Modifier
                .width(36.dp)
                .height(140.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            // Background Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .background(
                        color = Color(0xFF1E293B).copy(alpha = 0.5f),
                        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
                    )
            )

            // Progress Bar with Gradient
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(heightPercent / 100f)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = if (isGoalMet) {
                                listOf(
                                    Color(0xFF10B981),
                                    Color(0xFF34D399),
                                    Color(0xFF6EE7B7)
                                )
                            } else {
                                listOf(
                                    Color(0xFF475569),
                                    Color(0xFF64748B)
                                )
                            }
                        ),
                        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
                    )
            )

            // Step Count Tooltip
            if (day.steps > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = 8.dp)
                        .background(
                            color = Color.Black.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${(day.steps / 1000f).let { if (it < 10) "%.1f".format(it) else it.toInt().toString() }}k",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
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
//        AchievementCategory.LONGTERM to painterResource(R.drawable.workspace_premium),
//        AchievementCategory.CO2 to painterResource(R.drawable.air),
//        AchievementCategory.SPECIAL to painterResource(R.drawable.cards_giftcard),
//        AchievementCategory.GAMIFIED to painterResource(R.drawable.sports_esports)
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
fun AchievementCard(achievement: Achievement,onClick: () -> Unit) {

    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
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

//                Card(
//                    shape = RoundedCornerShape(8.dp),
//                    colors = CardDefaults.cardColors(
//                        containerColor = Color(0xFF10B981).copy(alpha = 0.2f)
//                    ),
//                    border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.3f)),
//                ) {
//                    Text(
//                        text = "🎁 ${achievement.reward}",
//                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
//                        fontSize = 11.sp,
//                        fontWeight = FontWeight.SemiBold,
//                        color = Color(0xFF10B981)
//                    )
//                }

                achievement.motivation?.let { motivation ->
                    Text(
                        text = "\"$motivation\"",
                        fontSize = 11.sp,
                        color = Color(0xFFFBBF24),
                        fontStyle = FontStyle.Italic
                    )
                }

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
fun AchievementDetailsModal(achievement: Achievement, onDismiss: () -> Unit) {
    val currentDate = DateUtils.getCurrentDate()
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .heightIn(max = LocalConfiguration.current.screenHeightDp.dp * 0.9f)
                .fillMaxHeight(0.9f),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF0F172A)
            ),
            border = BorderStroke(2.dp, achievement.colorStart.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    achievement.colorStart.copy(alpha = 0.8f),
                                    achievement.colorEnd.copy(alpha = 0.6f),
                                    Color(0xFF0F172A)
                                )
                            )
                        )
                        .padding(24.dp)
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.align(Alignment.TopEnd)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.baseline_close_24),
                            contentDescription = "Close",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .background(
                                    brush = Brush.linearGradient(
                                        colors = listOf(achievement.colorStart, achievement.colorEnd)
                                    ),
                                    shape = RoundedCornerShape(24.dp),
                                    alpha = if (achievement.unlocked) 1f else 0.4f
                                )
                                .then(
                                    if (achievement.unlocked) {
                                        Modifier.border(
                                            width = 3.dp,
                                            brush = Brush.linearGradient(
                                                colors = listOf(Color(0xFFFBBF24), Color(0xFFEAB308))
                                            ),
                                            shape = RoundedCornerShape(24.dp)
                                        )
                                    } else Modifier
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = achievement.icon),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(48.dp)
                            )
                            if (achievement.unlocked) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 8.dp, y = (-8).dp)
                                        .size(28.dp)
                                        .background(Color(0xFF10B981), CircleShape)
                                        .border(2.dp, Color.White, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("✓", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = if (achievement.unlocked) "🎉 UNLOCKED!" else "🔒 LOCKED",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (achievement.unlocked) Color(0xFFFBBF24) else Color(0xFF64748B)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = achievement.name,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Card(
                                shape = RoundedCornerShape(8.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = achievement.rarity.color.copy(alpha = 0.2f)
                                ),
                                border = BorderStroke(1.dp, achievement.rarity.color)
                            ) {
                                Text(
                                    text = achievement.rarity.name,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = achievement.rarity.color
                                )
                            }

                            Card(
                                shape = RoundedCornerShape(8.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = achievement.colorStart.copy(alpha = 0.2f)
                                ),
                                border = BorderStroke(1.dp, achievement.colorStart)
                            ) {
                                Text(
                                    text = achievement.category.name,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = achievement.colorStart
                                )
                            }
                        }
                    }

                    Divider(color = Color(0xFF1E293B))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Description",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF6EE7B7)
                        )
                        Text(
                            text = achievement.description,
                            fontSize = 15.sp,
                            color = Color.White,
                            lineHeight = 22.sp
                        )
                    }
                    // Impact Section
                    achievement.impacts?.let { impacts ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = Color(0xFF1E293B).copy(alpha = 0.5f)
                            ),
                            border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.3f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Text(
                                    text = "Impacts",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )

                                // Environmental Impact
                                if (impacts.environmental.isNotEmpty()) {
                                    ImpactSection(
                                        icon = painterResource(R.drawable.park),
                                        title = "Environmental Impact",
                                        items = impacts.environmental,
                                        color = Color(0xFF10B981)
                                    )
                                }

                                // Health Impact
                                if (impacts.health.isNotEmpty()) {
                                    ImpactSection(
                                        icon = painterResource(R.drawable.fitness_center),
                                        title = "Health Impact",
                                        items = impacts.health,
                                        color = Color(0xFFF97316)
                                    )
                                }

                                // Economic Impact
                                if (impacts.economic.isNotEmpty()) {
                                    ImpactSection(
                                        icon = painterResource(R.drawable.star_rate),
                                        title = "Economic Impact",
                                        items = impacts.economic,
                                        color = Color(0xFFFBBF24)
                                    )
                                }
                            }
                        }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFF10B981).copy(alpha = 0.15f)
                        ),
                        border = BorderStroke(1.dp, Color(0xFF10B981))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(
                                        Color(0xFF10B981).copy(alpha = 0.3f),
                                        RoundedCornerShape(12.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("🎁", fontSize = 24.sp)
                            }
                            Column {
                                Text(
                                    text = "Reward",
                                    fontSize = 12.sp,
                                    color = Color(0xFF6EE7B7)
                                )
                                Text(
                                    text = achievement.reward,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF10B981)
                                )
                            }
                        }
                    }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = Color(0xFF1E293B).copy(alpha = 0.5f)
                            ),
                            border = BorderStroke(1.dp, achievement.colorStart.copy(alpha = 0.3f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Progress",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "${achievement.progress}%",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = achievement.colorStart
                                    )
                                }

                                LinearProgressIndicator(
                                    progress = achievement.progress / 100f,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(12.dp)
                                        .clip(RoundedCornerShape(6.dp)),
                                    color = achievement.colorStart,
                                    trackColor = Color(0xFF1E293B)
                                )

                                val remaining = 100 - achievement.progress
                                if(!achievement.unlocked) {
                                    Text(
                                        text = "Only $remaining% more to unlock this achievement!",
                                        fontSize = 13.sp,
                                        color = Color(0xFF6EE7B7),
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                    achievement.motivation?.let { motivation ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = Color(0xFFFBBF24).copy(alpha = 0.15f)
                            ),
                            border = BorderStroke(1.dp, Color(0xFFFBBF24).copy(alpha = 0.3f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text("💡", fontSize = 24.sp)
                                Text(
                                    text = "\"$motivation\"",
                                    fontSize = 14.sp,
                                    fontStyle = FontStyle.Italic,
                                    color = Color(0xFFFBBF24),
                                    lineHeight = 20.sp,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    achievement.certificate?.let { cert ->
                        if (achievement.unlocked) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = Color(0xFFA78BFA).copy(alpha = 0.15f)
                                ),
                                border = BorderStroke(1.dp, Color(0xFFA78BFA))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.workspace_premium),
                                        contentDescription = null,
                                        tint = Color(0xFFA78BFA),
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Text(
                                        text = "Certificate Earned",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFA78BFA)
                                    )
                                    Text(
                                        text = cert,
                                        fontSize = 14.sp,
                                        color = Color.White,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    if (achievement.unlocked) {
                        val unlockedDate =  currentDate
                        Text(
                            text = "Unlocked on $unlockedDate",
                            fontSize = 12.sp,
                            color = Color(0xFF64748B),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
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
                text = "🌍 Small actions. Deep roots. Big change.",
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

// Day Details Modal
@Composable
fun DayDetailsModal(day: DayData, onDismiss: () -> Unit) {
    val distance = day.steps * 0.00078 // km
    val calories = (day.steps * 0.04).toInt() // kcal
    val co2Saved = day.steps * 0.0001 // kg
    val isGoalMet = day.steps >= day.goal

    val formatter = java.time.format.DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy")
    val dateStr = day.date?.format(formatter) ?: ""

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF1E293B)
            ),
            border = BorderStroke(2.dp, Color(0xFF10B981).copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = day.day,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF10B981)
                        )
                        Text(
                            text = dateStr,
                            fontSize = 12.sp,
                            color = Color(0xFF6EE7B7)
                        )
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(
                            painter = painterResource(R.drawable.baseline_close_24),
                            contentDescription = "Close",
                            tint = Color(0xFF6EE7B7),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Divider(color = Color(0xFF10B981).copy(alpha = 0.3f))

                // Main Step Count
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isGoalMet)
                            Color(0xFF10B981).copy(alpha = 0.2f)
                        else
                            Color(0xFF475569).copy(alpha = 0.2f)
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (isGoalMet) Color(0xFF10B981) else Color(0xFF475569)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = String.format("%,d", day.steps),
                            fontSize = 48.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isGoalMet) Color(0xFF10B981) else Color(0xFF94A3B8)
                        )
                        Text(
                            text = "steps",
                            fontSize = 16.sp,
                            color = Color(0xFF6EE7B7)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Progress indicator
                        val progress = (day.steps.toFloat() / day.goal * 100).coerceAtMost(100f)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LinearProgressIndicator(
                                progress = progress / 100f,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = if (isGoalMet) Color(0xFF10B981) else Color(0xFF64748B),
                                trackColor = Color(0xFF1E293B)
                            )
                            Text(
                                text = "${progress.toInt()}%",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isGoalMet) Color(0xFF10B981) else Color(0xFF94A3B8)
                            )
                        }

                        if (isGoalMet) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.emoji_events),
                                    contentDescription = null,
                                    tint = Color(0xFFFBBF24),
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Goal Achieved!",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF10B981)
                                )
                            }
                        }
                    }
                }

                // Stats Grid
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DayStatCard(
                            icon = painterResource(R.drawable.straighten),
                            label = "Distance",
                            value = String.format("%.2f km", distance),
                            color = Color(0xFF3B82F6),
                            modifier = Modifier.weight(1f)
                        )
                        DayStatCard(
                            icon = painterResource(R.drawable.localfire),
                            label = "Calories",
                            value = "$calories kcal",
                            color = Color(0xFFF97316),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DayStatCard(
                            icon = painterResource(R.drawable.air),
                            label = "CO₂ Saved",
                            value = String.format("%.2f kg", co2Saved),
                            color = Color(0xFF10B981),
                            modifier = Modifier.weight(1f)
                        )
                        DayStatCard(
                            icon = painterResource(R.drawable.walk),
                            label = "Minutes Walked",
                            value = "${(day.steps / 100)} ms",
                            color = Color(0xFF84CC16),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Motivational message
                val message = when {
                    day.steps >= 15000 -> "Outstanding performance! 🌟"
                    isGoalMet -> "Great job reaching your goal! 💪"
                    day.steps >= 5000 -> "Good progress, keep going! 🚶"
                    else -> "Every step counts! 🌱"
                }

                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF064E3B).copy(alpha = 0.3f)
                    ),
                    border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.3f))
                ) {
                    Text(
                        text = message,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        textAlign = TextAlign.Center,
                        color = Color(0xFF6EE7B7),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun DayStatCard(
    icon: Painter,
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = color.copy(alpha = 0.15f)
        ),
        border = BorderStroke(1.dp, color.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                painter = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = label,
                fontSize = 11.sp,
                color = Color(0xFF9CA3AF)
            )
            Text(
                text = value,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = color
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
        1 -> R.drawable.leaves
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
fun getImpactsForAchievement(id: Int): AchievementImpacts? {
    return when (id) {
        1 -> AchievementImpacts(
            environmental = listOf(
                "Saves ~1.5–2.5 kg CO₂ per day",
                "Reduces air pollution & fuel consumption",
                "Less traffic and noise pollution"
            ),
            health = listOf(
                "Improves heart health",
                "Helps maintain healthy weight",
                "Reduces stress & improves mood",
                "Better stamina and sleep quality"
            ),
            economic = listOf(
                "Saves fuel & transport money",
                "Lowers healthcare expenses over time"
            )
        )
        2 -> AchievementImpacts(
            environmental = listOf(
                "~4.5–7.5 kg CO₂ saved",
                "Contributes to cleaner air quality",
                "Equivalent to avoiding 30–40 km of car travel"
            ),
            health = listOf(
                "Boosts cardiovascular fitness",
                "Improves mental well-being",
                "Increases energy levels"
            ),
            economic = listOf(
                "Saves on transportation costs",
                "Reduces medical expenses"
            )
        )
        3 -> AchievementImpacts(
            environmental = listOf(
                "~10.5–17.5 kg CO₂ saved",
                "Supports reforestation efforts",
                "Reduces urban heat island effect"
            ),
            health = listOf(
                "Significant fitness improvement",
                "Lower risk of chronic diseases",
                "Better sleep patterns"
            ),
            economic = listOf(
                "Substantial fuel savings",
                "Long-term health cost reduction",
                "Potential insurance benefits"
            )
        )
        4 -> AchievementImpacts(
            environmental = listOf(
                "~22.5–37.5 kg CO₂ saved",
                "Improves local air quality",
                "Reduces greenhouse gases"
            ),
            health = listOf(
                "Cleaner air benefits respiratory health",
                "Outdoor activity boosts immunity",
                "Stress reduction from nature exposure"
            ),
            economic = listOf(
                "Zero fuel costs for walking",
                "Reduced environmental healthcare burden"
            )
        )
        5 -> AchievementImpacts(
            environmental = listOf(
                "~45–75 kg CO₂ saved",
                "Equivalent to avoiding 300–380 km of car travel",
                "Comparable to the carbon absorbed by 2–3 mature trees in a year"
            ),
            health = listOf(
                "Cleaner air benefits respiratory health",
                "Outdoor activity boosts immunity",
                "Improved sleep, mood, and focus"
            ),
            economic = listOf(
                "Zero fuel costs for walking",
                "Reduced environmental healthcare burden"
            )
        )
        else -> AchievementImpacts(
            environmental = listOf(
                "Contributes to environmental protection",
                "Reduces carbon footprint"
            ),
            health = listOf(
                "Promotes active lifestyle",
                "Improves overall wellness"
            ),
            economic = listOf(
                "Saves money on transport",
                "Long-term health savings"
            )
        )
    }
}

@Composable
fun ImpactSection(
    icon: Painter,
    title: String,
    items: List<String>,
    color: Color
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }

        Column(
            modifier = Modifier.padding(start = 28.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items.forEach { item ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = "•",
                        fontSize = 14.sp,
                        color = Color(0xFF6EE7B7)
                    )
                    Text(
                        text = item,
                        fontSize = 14.sp,
                        color = Color(0xFF6EE7B7),
                        lineHeight = 20.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}