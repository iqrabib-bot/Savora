@file:OptIn(ExperimentalMaterial3Api::class)
package com.example.ui.screens

import android.app.DatePickerDialog
import android.widget.DatePicker
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.data.models.MealSlot
import com.example.data.models.Recipe
import com.example.ui.components.*
import com.example.ui.theme.DarkCharcoalText
import com.example.ui.theme.SageGreen
import com.example.ui.theme.Terracotta
import com.example.ui.theme.WarmHoney
import com.example.ui.viewmodel.SavoraViewModel
import com.example.ui.viewmodel.UIState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

// ==========================================
// 1. SPLASH SCREEN (TTS + STAGGERED ENTRANCE)
// ==========================================

@Composable
fun SplashScreen(navController: NavController, viewModel: SavoraViewModel) {
    var animateStart by remember { mutableStateOf(false) }
    val letters = listOf("S", "a", "v", "o", "r", "a")
    
    val pulseScale by animateFloatAsState(
        targetValue = if (animateStart) 1.1f else 0.8f,
        animationSpec = repeatable(
            iterations = 2,
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "LogoPulseScale"
    )

    LaunchedEffect(Unit) {
        animateStart = true
        viewModel.triggerSplashVoice()
        delay(2400)
        if (viewModel.hasSeenOnboarding.value) {
            navController.navigate("home") {
                popUpTo("splash") { inclusive = true }
            }
        } else {
            navController.navigate("onboarding") {
                popUpTo("splash") { inclusive = true }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(colors = listOf(Terracotta, Color(0xFFC85025)))),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(110.dp)
                    .graphicsLayer(scaleX = pulseScale, scaleY = pulseScale)
                    .background(Color.White.copy(alpha = 0.15f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.RestaurantMenu,
                    contentDescription = "Logo",
                    tint = Color.White,
                    modifier = Modifier.size(60.dp)
                )
            }
            Spacer(modifier = Modifier.height(28.dp))
            Row(horizontalArrangement = Arrangement.Center) {
                letters.forEachIndexed { idx, char ->
                    var isVisible by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) {
                        delay(idx * 150L)
                        isVisible = true
                    }
                    AnimatedVisibility(
                        visible = isVisible,
                        enter = fadeIn() + slideInVertically(initialOffsetY = { 30 }) + scaleIn(initialScale = 0.5f)
                    ) {
                        Text(
                            text = char,
                            color = Color.White,
                            fontSize = 42.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Smart Recipes | Meal Scheduler",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 14.sp,
                letterSpacing = 2.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

// ==========================================
// 2. ONBOARDING SCREEN
// ==========================================

@Composable
fun OnboardingScreen(navController: NavController, viewModel: SavoraViewModel) {
    var step by remember { mutableStateOf(0) }
    val slides = listOf(
        Triple("Discovery", "Explore delicious free recipes with instant dynamic search.", Icons.Default.Search),
        Triple("Calendar", "Organize breakfast, lunch, and dinner plans securely.", Icons.Default.CalendarMonth),
        Triple("Nutrients", "Calculate live macronutrient metrics using CalorieNinjas.", Icons.Default.PieChart)
    )
    val cur = slides[step]

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = {
                    viewModel.setOnboardingSeen()
                    navController.navigate("home") { popUpTo("onboarding") { inclusive = true } }
                }) {
                    Text("Skip", color = Terracotta, fontWeight = FontWeight.Bold)
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(150.dp)
                        .background(Terracotta.copy(alpha = 0.12f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = cur.third, contentDescription = null, tint = Terracotta, modifier = Modifier.size(72.dp))
                }
                Spacer(modifier = Modifier.height(24.dp))
                Text(cur.first, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(12.dp))
                Text(cur.second, fontSize = 15.sp, textAlign = TextAlign.Center, color = Color.Gray, modifier = Modifier.padding(horizontal = 16.dp))
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.padding(bottom = 24.dp)) {
                    slides.indices.forEach { idx ->
                        Box(
                            modifier = Modifier
                                .size(if (idx == step) 16.dp else 8.dp, 8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (idx == step) Terracotta else Color.LightGray)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                }
                Button(
                    onClick = {
                        if (step < slides.size - 1) step++ else {
                            viewModel.setOnboardingSeen()
                            navController.navigate("home") { popUpTo("onboarding") { inclusive = true } }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Terracotta),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("next_button")
                ) {
                    Text(if (step == slides.size - 1) "Get Started" else "Next", color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

// ==========================================
// 3. HOME VIEW (RECIPES INDEX)
// ==========================================

@Composable
fun SavoraFilterChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) Terracotta else Color.White)
            .clickable { onClick() }
            .border(
                width = 1.dp,
                color = if (selected) Color.Transparent else Terracotta.copy(alpha = 0.15f),
                shape = RoundedCornerShape(20.dp)
            )
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("chip_$text"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (selected) Color.White else DarkCharcoalText.copy(alpha = 0.7f),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun HomeView(navController: NavController, viewModel: SavoraViewModel) {
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val recipesState by viewModel.recipesState.collectAsStateWithLifecycle()
    val maxCookingTime by viewModel.maxCookingTimeFilter.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .background(Color(0xFFFFFBF5))
                    .statusBarsPadding()
            ) {
                if (isOnline) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SageGreen)
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(Color.White, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "ONLINE MODE • ALL SYSTEMS SYNCED",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.error)
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "OFFLINE MODE • WORKING LOCAL",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Savora",
                            fontSize = 28.sp,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            color = Terracotta
                        )
                        Text(
                            text = "Welcome back, Chef",
                            fontSize = 12.sp,
                            color = DarkCharcoalText.copy(alpha = 0.6f),
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { navController.navigate("analytics") },
                            modifier = Modifier
                                .size(40.dp)
                                .background(Terracotta.copy(alpha = 0.1f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = "Alerts",
                                tint = Terracotta,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(Terracotta, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "JD",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        },
        bottomBar = { SavoraBottomNav(navController, "recipes") }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            val keyboard = LocalSoftwareKeyboardController.current
            var queryState by remember { mutableStateOf(searchQuery) }
            val isGeminiSearchMode by viewModel.isGeminiSearchMode.collectAsStateWithLifecycle()

            OutlinedTextField(
                value = queryState,
                onValueChange = {
                    queryState = it
                    viewModel.setSearchQuery(it)
                },
                placeholder = { 
                    Text(
                        text = if (isGeminiSearchMode) "Ask Gemini (e.g., 'high protein salad')" else "Search 5,000+ recipes...", 
                        color = DarkCharcoalText.copy(alpha = 0.4f)
                    ) 
                },
                leadingIcon = { 
                    Icon(
                        imageVector = if (isGeminiSearchMode) Icons.Default.AutoAwesome else Icons.Default.Search, 
                        contentDescription = null, 
                        tint = if (isGeminiSearchMode) Terracotta else DarkCharcoalText.copy(alpha = 0.4f)
                    ) 
                },
                trailingIcon = {
                    if (queryState.isNotEmpty()) {
                        IconButton(onClick = { queryState = ""; viewModel.setSearchQuery("") }) {
                            Icon(Icons.Default.Clear, null)
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedBorderColor = Terracotta,
                    unfocusedBorderColor = Terracotta.copy(alpha = 0.2f),
                    focusedTextColor = DarkCharcoalText,
                    unfocusedTextColor = DarkCharcoalText
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp)
                    .shadow(elevation = 2.dp, shape = RoundedCornerShape(16.dp), spotColor = Terracotta.copy(alpha = 0.1f))
                    .testTag("recipe_search_bar")
            )

            // Search Mode Toggle Component (Classic vs Gemini AI)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFF5EFE6)) // light background container
                    .padding(4.dp)
                    .testTag("gemini_search_mode_toggle"),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Classic Mode Tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (!isGeminiSearchMode) Color.White else Color.Transparent)
                        .clickable { 
                            queryState = ""
                            viewModel.toggleGeminiSearchMode(false) 
                        }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Restaurant,
                            contentDescription = null,
                            tint = if (!isGeminiSearchMode) Terracotta else DarkCharcoalText.copy(alpha = 0.5f),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Standard Search",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (!isGeminiSearchMode) DarkCharcoalText else DarkCharcoalText.copy(alpha = 0.5f)
                        )
                    }
                }

                // AI Search Mode Tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isGeminiSearchMode) Terracotta else Color.Transparent)
                        .clickable { 
                            queryState = ""
                            viewModel.toggleGeminiSearchMode(true) 
                        }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = if (isGeminiSearchMode) Color.White else DarkCharcoalText.copy(alpha = 0.5f),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Gemini AI Search",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isGeminiSearchMode) Color.White else DarkCharcoalText.copy(alpha = 0.5f)
                        )
                    }
                }
            }

            // Dynamic Chip Category Strip
            LazyRow(
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            ) {
                item {
                    SavoraFilterChip(
                        text = "All Recipes",
                        selected = (selectedCategory == "All"),
                        onClick = { viewModel.setSelectedCategory("All") }
                    )
                }
                items(categories) { cat ->
                    SavoraFilterChip(
                        text = cat.strCategory,
                        selected = (selectedCategory == cat.strCategory),
                        onClick = { viewModel.setSelectedCategory(cat.strCategory) }
                    )
                }
            }

            // Prep limit slider
            Text("Cooking threshold under: ${maxCookingTime} minutes", fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 20.dp, top = 6.dp))
            Slider(
                value = maxCookingTime.toFloat(),
                onValueChange = { viewModel.setMaxCookingTime(it.toInt()) },
                valueRange = 15f..60f,
                steps = 8,
                colors = SliderDefaults.colors(thumbColor = Terracotta, activeTrackColor = Terracotta),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
            )

            Box(modifier = Modifier.fillMaxSize().weight(1f).padding(horizontal = 10.dp)) {
                when (val state = recipesState) {
                    is UIState.Loading -> {
                        LazyVerticalGrid(columns = GridCells.Fixed(2), modifier = Modifier.fillMaxSize()) {
                            items(6) { ShimmerRecipeCard() }
                        }
                    }
                    is UIState.Success -> {
                        val filtered = state.data.filter { it.cookingTime <= maxCookingTime }
                        if (filtered.isEmpty()) {
                            RecipesEmptyState(queryState)
                        } else {
                            LazyVerticalGrid(columns = GridCells.Fixed(2), modifier = Modifier.fillMaxSize()) {
                                itemsIndexed(filtered) { index, r ->
                                    AnimatedEntranceContainer(delayMillis = index * 50) {
                                        RecipeCard(
                                            recipe = r,
                                            onClick = { navController.navigate("recipe_detail/${r.id}") },
                                            onFavToggle = { viewModel.toggleFavorite(r) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    is UIState.Error -> {
                        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.ErrorOutline, null, tint = Terracotta, modifier = Modifier.size(48.dp))
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(state.message, textAlign = TextAlign.Center, modifier = Modifier.padding(16.dp))
                            Button(onClick = { viewModel.triggerDefaultRecipes() }, colors = ButtonDefaults.buttonColors(containerColor = Terracotta)) {
                                Text("Retry Connection", color = Color.White)
                            }
                        }
                    }
                    else -> {}
                }
            }
        }
    }
}

@Composable
fun RecipesEmptyState(query: String) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.Info, null, tint = Color.LightGray, modifier = Modifier.size(64.dp))
        Spacer(modifier = Modifier.height(12.dp))
        Text("No cookbook matches found", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text("No meals matching '$query' or the chosen preparation filters exist.", color = Color.Gray, fontSize = 13.sp, textAlign = TextAlign.Center)
    }
}

// ==========================================
// 4. RECIPE DETAIL PANEL
// ==========================================

@Composable
fun RecipeDetailScreen(navController: NavController, recipeId: String, viewModel: SavoraViewModel) {
    val detailState by viewModel.recipeDetailState.collectAsStateWithLifecycle()
    val nutritionState by viewModel.nutritionState.collectAsStateWithLifecycle()
    var showScheduleDialog by remember { mutableStateOf(false) }

    LaunchedEffect(recipeId) {
        viewModel.loadRecipeDetails(recipeId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Details Breakdown", fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif) },
                navigationIcon = {
                    IconButton(onClick = { navController.navigateUp() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFFFFBF5),
                    titleContentColor = Terracotta,
                    navigationIconContentColor = Terracotta
                )
            )
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding).background(MaterialTheme.colorScheme.background)) {
            when (val state = detailState) {
                is UIState.Loading -> {
                    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                        Box(modifier = Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(16.dp)).background(ShimmerBrush()))
                        Spacer(modifier = Modifier.height(20.dp))
                        Box(modifier = Modifier.fillMaxWidth(0.5f).height(24.dp).background(ShimmerBrush()))
                    }
                }
                is UIState.Success -> {
                    val recipe = state.data
                    LazyColumn(modifier = Modifier.fillMaxSize().padding(bottom = 76.dp)) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().height(230.dp)) {
                                AsyncImage(model = recipe.thumbnail, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp).align(Alignment.BottomStart),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(modifier = Modifier.background(Terracotta, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 6.dp)) {
                                        Text(recipe.category, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                    FavoriteButton(isFavorite = recipe.isFavorite, onToggle = { viewModel.toggleFavorite(recipe) })
                                }
                            }
                        }

                        item {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(recipe.name, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.AccessTime, null, tint = Terracotta, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("${recipe.cookingTime} Mins Prep Time (Approx)", fontSize = 13.sp, color = Color.Gray)
                                }
                            }
                        }

                        // Nutrition index Card
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("CalorieNinjas Nutrition Indicators", fontWeight = FontWeight.Bold, color = Terracotta, fontSize = 14.sp)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    when (val nut = nutritionState) {
                                        is UIState.Loading -> {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Terracotta)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text("Evaluating ingredient metrics...", fontSize = 12.sp)
                                            }
                                        }
                                        is UIState.Success -> {
                                            val data = nut.data
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                                                NutrientCircle("Calories", "${data.calories.toInt()} kcal", Terracotta, 0.8f)
                                                NutrientCircle("Fats", "${data.fat.toInt()}g", WarmHoney, 0.5f)
                                                NutrientCircle("Prot.", "${data.protein.toInt()}g", SageGreen, 0.7f)
                                                NutrientCircle("Carbs", "${data.carbohydrates.toInt()}g", Color(0xFF5A99C8), 0.6f)
                                            }
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Text("• Fiber weight: ${data.fiber.toInt()}g | sugar: ${data.sugar.toInt()}g", fontSize = 12.sp, fontStyle = FontStyle.Italic, color = Color.Gray)
                                        }
                                        is UIState.Error -> {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("Unchecked. Paste custom credentials in settings.", fontSize = 12.sp, color = Color.Gray, modifier = Modifier.weight(1f))
                                                Button(onClick = { viewModel.retryNutritionAnalysis(recipe.ingredients) }, colors = ButtonDefaults.buttonColors(containerColor = Terracotta), modifier = Modifier.height(30.dp)) {
                                                    Text("Retry", fontSize = 10.sp, color = Color.White)
                                                }
                                            }
                                        }
                                        else -> {}
                                    }
                                }
                            }
                        }

                        item {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Required ingredients", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Spacer(modifier = Modifier.height(8.dp))
                                recipe.ingredients.forEach { i ->
                                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("• ${i.name}", fontSize = 14.sp)
                                        Text(i.measure, fontSize = 14.sp, color = SageGreen, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        item {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Directions & Steps", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Spacer(modifier = Modifier.height(8.dp))
                                recipe.instructions.forEachIndexed { idx, st ->
                                    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))) {
                                        Row(modifier = Modifier.padding(12.dp)) {
                                            Box(modifier = Modifier.size(24.dp).background(Terracotta, CircleShape), contentAlignment = Alignment.Center) {
                                                Text("${idx + 1}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(st, fontSize = 14.sp, lineHeight = 19.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Box(modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter).background(MaterialTheme.colorScheme.surface).padding(12.dp)) {
                        Button(
                            onClick = { showScheduleDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Terracotta),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(46.dp).testTag("schedule_meal_action_button")
                        ) {
                            Icon(Icons.Default.CalendarMonth, null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Assign & Schedule Meal Planner", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (showScheduleDialog) {
                        MealPlanAssignmentDialog(recipe = recipe, viewModel = viewModel, onDismiss = { showScheduleDialog = false })
                    }
                }
                is UIState.Error -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Error Loading Details: ${state.message}", color = MaterialTheme.colorScheme.error)
                    }
                }
                else -> {}
            }
        }
    }
}

@Composable
fun NutrientCircle(label: String, value: String, color: Color, ratio: Float) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(progress = ratio, color = color, strokeWidth = 5.dp, modifier = Modifier.size(52.dp))
            Text(value, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(label, fontSize = 11.sp, color = Color.Gray)
    }
}

// ==========================================
// 5. MEAL PLANNER SCREEN
// ==========================================

@Composable
fun MealPlannerScreen(navController: NavController, viewModel: SavoraViewModel) {
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedScheduleDate.collectAsStateWithLifecycle()
    val mealPlans by viewModel.mealPlans.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val todaysPlans = mealPlans.filter { it.date == selectedDate }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Meal Plans & Schedules", fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif) },
                    actions = {
                        IconButton(onClick = {
                            val calendar = Calendar.getInstance()
                            try {
                                val currentParsed = sdf.parse(selectedDate)
                                if (currentParsed != null) calendar.time = currentParsed
                            } catch (e: Exception) {}
                            DatePickerDialog(
                                context,
                                { _: DatePicker, year: Int, month: Int, dayOfMonth: Int ->
                                    val newCal = Calendar.getInstance()
                                    newCal.set(year, month, dayOfMonth)
                                    viewModel.setSelectedScheduleDate(sdf.format(newCal.time))
                                },
                                calendar.get(Calendar.YEAR),
                                calendar.get(Calendar.MONTH),
                                calendar.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        }) { Icon(Icons.Default.DateRange, "Date selector") }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color(0xFFFFFBF5),
                        titleContentColor = Terracotta,
                        actionIconContentColor = Terracotta
                    )
                )
                ConnectivityBanner(isOnline = isOnline)
            }
        },
        bottomBar = { SavoraBottomNav(navController, "planner") }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding).background(MaterialTheme.colorScheme.background)) {
            // Horizontal weekday strip Mon-Sun
            Row(
                modifier = Modifier.fillMaxWidth().background(Terracotta.copy(alpha = 0.08f)).padding(vertical = 12.dp, horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val cal = Calendar.getInstance()
                cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                for (i in 0..6) {
                    val dateVal = cal.time
                    val calendarStr = sdf.format(dateVal)
                    val isSelected = calendarStr == selectedDate
                    val dayName = SimpleDateFormat("EEE", Locale.getDefault()).format(dateVal)
                    val dayNum = SimpleDateFormat("d", Locale.getDefault()).format(dateVal)

                    Card(
                        modifier = Modifier.weight(1f).padding(horizontal = 2.dp).clickable { viewModel.setSelectedScheduleDate(calendarStr) },
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = if (isSelected) Terracotta else Color.Transparent)
                    ) {
                        Column(modifier = Modifier.padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(dayName, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (isSelected) Color.White else Color.Gray)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(dayNum, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = if (isSelected) Color.White else MaterialTheme.colorScheme.onBackground)
                        }
                    }
                    cal.add(Calendar.DAY_OF_YEAR, 1)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text("Schedules for: ${formatHumanReadableDate(selectedDate)}", fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.padding(start = 16.dp))
            Spacer(modifier = Modifier.height(6.dp))

            if (todaysPlans.isEmpty()) {
                PlannerEmptyState()
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                    items(todaysPlans) { plan ->
                        val slotEnum = MealSlot.values().find { it.name == plan.slot } ?: MealSlot.BREAKFAST
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).shadow(2.dp, RoundedCornerShape(16.dp)),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                AsyncImage(model = plan.strMealThumb, contentDescription = null, modifier = Modifier.size(60.dp).clip(RoundedCornerShape(10.dp)), contentScale = ContentScale.Crop)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("${slotEnum.iconUnicode} ${slotEnum.label}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Terracotta)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(plan.strCategory, fontSize = 10.sp, color = SageGreen, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(plan.strMeal, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = { viewModel.removeMealPlan(plan.id) }, modifier = Modifier.testTag("delete_plan_${plan.id}")) {
                                    Icon(Icons.Default.Delete, "Delete", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PlannerEmptyState() {
    Column(modifier = Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(Icons.Default.CalendarToday, null, tint = Color.LightGray, modifier = Modifier.size(72.dp))
        Spacer(modifier = Modifier.height(12.dp))
        Text("No scheduled meal plans", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text("Tweak recipe details screens and assign them to your culinary calendar slots.", color = Color.Gray, fontSize = 13.sp, textAlign = TextAlign.Center)
    }
}

fun formatHumanReadableDate(dateStr: String): String {
    return try {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(dateStr)
        if (parsed != null) SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault()).format(parsed) else dateStr
    } catch (e: Exception) { dateStr }
}

@Composable
fun MealPlanAssignmentDialog(recipe: Recipe, viewModel: SavoraViewModel, onDismiss: () -> Unit) {
    var chosen by remember { mutableStateOf(MealSlot.BREAKFAST) }
    val sDate by viewModel.selectedScheduleDate.collectAsStateWithLifecycle()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log To Planner", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Schedule ${recipe.name} for date: $sDate", fontSize = 14.sp)
                Text("Select Target Slot:", fontWeight = FontWeight.Bold, color = Terracotta, fontSize = 12.sp)
                MealSlot.values().forEach { slot ->
                    Row(modifier = Modifier.fillMaxWidth().clickable { chosen = slot }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = (chosen == slot), onClick = { chosen = slot }, colors = RadioButtonDefaults.colors(selectedColor = Terracotta))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("${slot.iconUnicode} ${slot.label}", fontSize = 14.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { viewModel.scheduleMeal(sDate, chosen, recipe); onDismiss() }, colors = ButtonDefaults.buttonColors(containerColor = Terracotta)) {
                Text("Confirm Log", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Dismiss", color = Color.Gray) }
        }
    )
}

// ==========================================
// 6. FAVORITES VIEW
// ==========================================

@Composable
fun FavoritesScreen(navController: NavController, viewModel: SavoraViewModel) {
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val list by viewModel.favorites.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("My Favorites Cookbook", fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif) },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color(0xFFFFFBF5),
                        titleContentColor = Terracotta
                    )
                )
                ConnectivityBanner(isOnline = isOnline)
            }
        },
        bottomBar = { SavoraBottomNav(navController, "favorites") }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding).background(MaterialTheme.colorScheme.background)) {
            if (list.isEmpty()) {
                FavoritesEmptyState()
            } else {
                LazyVerticalGrid(columns = GridCells.Fixed(2), modifier = Modifier.fillMaxSize().padding(8.dp)) {
                    itemsIndexed(list) { index, r ->
                        AnimatedEntranceContainer(delayMillis = index * 50) {
                            RecipeCard(
                                recipe = r,
                                onClick = { navController.navigate("recipe_detail/${r.id}") },
                                onFavToggle = { viewModel.toggleFavorite(r) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FavoritesEmptyState() {
    Column(modifier = Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(Icons.Default.FavoriteBorder, null, tint = Color.LightGray, modifier = Modifier.size(72.dp))
        Spacer(modifier = Modifier.height(12.dp))
        Text("Your cookbook binder is empty", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text("Log favorites recipe cards across lists by toggling their interactive bouncing hearts.", color = Color.Gray, fontSize = 13.sp, textAlign = TextAlign.Center)
    }
}

// ==========================================
// 7. ANALYTICS MONITOR PANEL (LIVE GRAPHS)
// ==========================================

@Composable
fun AnalyticsDashboardScreen(navController: NavController, viewModel: SavoraViewModel) {
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val favoritesList by viewModel.favorites.collectAsStateWithLifecycle()
    val rawMealPlans by viewModel.mealPlans.collectAsStateWithLifecycle()
    val viewsList by viewModel.recipeViewLogs.collectAsStateWithLifecycle()

    val categoryStats = remember(viewsList, rawMealPlans) {
        val countMap = mutableMapOf<String, Int>()
        viewsList.forEach { log -> countMap[log.category] = (countMap[log.category] ?: 0) + 1 }
        rawMealPlans.forEach { pl -> countMap[pl.strCategory] = (countMap[pl.strCategory] ?: 0) + 1 }
        countMap
    }

    val dailyCalories = remember(rawMealPlans) {
        val dayMap = mutableMapOf("Mon" to 0.0, "Tue" to 0.0, "Wed" to 0.0, "Thu" to 0.0, "Fri" to 0.0, "Sat" to 0.0, "Sun" to 0.0)
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val formatter = SimpleDateFormat("EEE", Locale.getDefault())
        rawMealPlans.forEach { pl ->
            try {
                val parsed = sdf.parse(pl.date)
                if (parsed != null) {
                    val dayName = formatter.format(parsed)
                    dayMap[dayName] = (dayMap[dayName] ?: 0.0) + 600.0
                }
            } catch (e: Exception) {}
        }
        dayMap
    }

    val totalCalories = dailyCalories.values.sum()
    val averageCalories = if (rawMealPlans.isNotEmpty()) totalCalories / 7 else 0.0

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Kitchen Log Metrics", fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif) },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color(0xFFFFFBF5),
                        titleContentColor = Terracotta
                    )
                )
                ConnectivityBanner(isOnline = isOnline)
            }
        },
        bottomBar = { SavoraBottomNav(navController, "analytics") }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatPanelCard("Bookmarked", "${favoritesList.size}", Icons.Default.Favorite, Terracotta, modifier = Modifier.weight(1f))
                StatPanelCard("Scheduled", "${rawMealPlans.size}", Icons.Default.CalendarToday, SageGreen, modifier = Modifier.weight(1f))
                StatPanelCard("Checked Out", "${viewsList.size}", Icons.Default.Visibility, WarmHoney, modifier = Modifier.weight(1f))
            }

            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Popular Categories Index", fontWeight = FontWeight.Bold, color = Terracotta, fontSize = 15.sp)
                    Text("Aggregated across scheduled plans & recent views.", fontSize = 11.sp, color = Color.Gray)
                    Spacer(modifier = Modifier.height(12.dp))
                    CategoryPieChart(categoryStats)
                }
            }

            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Weekly Calorie Estimates", fontWeight = FontWeight.Bold, color = Terracotta, fontSize = 15.sp)
                        Box(modifier = Modifier.background(SageGreen.copy(alpha = 0.14f), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 4.dp)) {
                            Text("Avg: ${averageCalories.toInt()} kcal", color = SageGreen, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                    Text("Calculated from active portion sizes.", fontSize = 11.sp, color = Color.Gray)
                    Spacer(modifier = Modifier.height(12.dp))
                    if (rawMealPlans.isEmpty()) {
                        Box(modifier = Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
                            Text("Logs are empty. Design schedules to populate graph panels.", fontSize = 12.sp, color = Color.Gray)
                        }
                    } else {
                        WeeklyCalorieBarChart(dailyCalories)
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
fun StatPanelCard(label: String, value: String, icon: ImageVector, color: Color, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier.shadow(2.dp, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(label, fontSize = 10.sp, color = Color.Gray, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }
    }
}

// ==========================================
// 8. SETTINGS VIEW
// ==========================================

@Composable
fun SettingsView(navController: NavController, viewModel: SavoraViewModel) {
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
    val isTtsEnabled by viewModel.isTtsEnabled.collectAsStateWithLifecycle()
    val keyOverride by viewModel.calorieNinjasKey.collectAsStateWithLifecycle()

    var keyInput by remember { mutableStateOf(keyOverride) }
    var hideKeyText by remember { mutableStateOf(true) }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Settings & Credentials", fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif) },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color(0xFFFFFBF5),
                        titleContentColor = Terracotta
                    )
                )
                ConnectivityBanner(isOnline = isOnline)
            }
        },
        bottomBar = { SavoraBottomNav(navController, "settings") }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("App Theme Settings", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Terracotta)
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.shadow(1.dp)) {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.DarkMode, null, tint = Terracotta)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Dark Mode Theme Layout", fontWeight = FontWeight.Bold)
                    }
                    Switch(checked = isDarkMode, onCheckedChange = { viewModel.toggleDarkMode(it) }, colors = SwitchDefaults.colors(checkedThumbColor = Terracotta, checkedTrackColor = Terracotta.copy(alpha = 0.5f)))
                }
            }

            Text("Audio Voice Options", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Terracotta)
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.shadow(1.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.RecordVoiceOver, null, tint = Terracotta)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Splash Voice Greeting", fontWeight = FontWeight.Bold)
                        }
                        Switch(checked = isTtsEnabled, onCheckedChange = { viewModel.toggleTtsMode(it) }, colors = SwitchDefaults.colors(checkedThumbColor = Terracotta, checkedTrackColor = Terracotta.copy(alpha = 0.5f)))
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Announces \"Savora\" in a friendly synthesized accent upon starting up the landing splash.", fontSize = 11.sp, color = Color.Gray, lineHeight = 16.sp)
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(onClick = { viewModel.triggerSplashVoice() }, colors = ButtonDefaults.buttonColors(containerColor = Terracotta), modifier = Modifier.align(Alignment.End).testTag("test_voice_button")) {
                        Text("Test Speech Verbal Greeting", color = Color.White, fontSize = 12.sp)
                    }
                }
            }

            Text("External Api Configuration", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Terracotta)
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.shadow(1.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("CalorieNinjas API Key", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Terracotta)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Configure your personal credentials below to automatically map macronutrient weights via CalorieNinjas APIs.", fontSize = 11.sp, color = Color.Gray, lineHeight = 16.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = keyInput,
                        onValueChange = { keyInput = it },
                        label = { Text("API Key Credentials") },
                        singleLine = true,
                        visualTransformation = if (hideKeyText) PasswordVisualTransformation() else VisualTransformation.None,
                        trailingIcon = {
                            IconButton(onClick = { hideKeyText = !hideKeyText }) { Icon(imageVector = if (hideKeyText) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = null) }
                        },
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Terracotta),
                        modifier = Modifier.fillMaxWidth().testTag("calorie_ninjas_key_input")
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = { viewModel.updateCalorieNinjasKey(keyInput) }, colors = ButtonDefaults.buttonColors(containerColor = Terracotta), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth().testTag("save_api_key_button")) {
                        Text("Apply & Persist Secrets Settings", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ==========================================
// 9. ANIMATED INTERACTIVE BOTTOM NAVIGATION BAR
// ==========================================

@Composable
fun SavoraBottomNav(navController: NavController, activeTab: String) {
    val items = listOf(
        Triple("recipes", "Recipes", Icons.Default.Restaurant),
        Triple("planner", "Planner", Icons.Default.CalendarMonth),
        Triple("favorites", "Cookbook", Icons.Default.Favorite),
        Triple("analytics", "Metrics", Icons.Default.Analytics),
        Triple("settings", "Settings", Icons.Default.Settings)
    )

    NavigationBar(
        containerColor = Color.White,
        tonalElevation = 8.dp,
        modifier = Modifier.drawBehind {
            drawLine(
                color = Terracotta.copy(alpha = 0.1f),
                start = Offset(0f, 0f),
                end = Offset(size.width, 0f),
                strokeWidth = 1.dp.toPx()
            )
        }
    ) {
        items.forEach { tab ->
            val isSelected = (activeTab == tab.first)
            NavigationBarItem(
                selected = isSelected,
                onClick = {
                    if (!isSelected) {
                        navController.navigate(
                            when (tab.first) {
                                "recipes" -> "home"
                                "planner" -> "meal_planner"
                                "favorites" -> "favorites"
                                "analytics" -> "analytics"
                                else -> "settings"
                            }
                        ) {
                            popUpTo("home") { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                icon = { 
                    Icon(
                        imageVector = tab.third, 
                        contentDescription = tab.second, 
                        tint = if (isSelected) Color.White else DarkCharcoalText.copy(alpha = 0.4f), 
                        modifier = Modifier.size(22.dp)
                    ) 
                },
                label = { 
                    Text(
                        tab.second, 
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium, 
                        color = if (isSelected) DarkCharcoalText else DarkCharcoalText.copy(alpha = 0.4f), 
                        fontSize = 10.sp
                    ) 
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color.White,
                    unselectedIconColor = DarkCharcoalText.copy(alpha = 0.4f),
                    selectedTextColor = DarkCharcoalText,
                    unselectedTextColor = DarkCharcoalText.copy(alpha = 0.4f),
                    indicatorColor = Terracotta
                ),
                modifier = Modifier.testTag("nav_item_${tab.first}")
            )
        }
    }
}
