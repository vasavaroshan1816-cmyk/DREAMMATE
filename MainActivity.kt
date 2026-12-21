package com.dreammate.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray

data class Story(
    val id: String,
    val title: String,
    val category: String,
    val about: String,
    val cast: String,
    val opening: String
)

private val Pink = Color(0xFFFF4D91)
private val Purple = Color(0xFF9333EA)
private val Dark = Color(0xFF100B1B)
private val CardDark = Color(0xFF21152F)
private val Glow = Brush.linearGradient(
    listOf(Color(0xFF9D174D), Color(0xFF581C87))
)

fun loadStories(c: Context): List<Story> {
    val json = c.assets.open("stories.json")
        .bufferedReader().use { it.readText() }

    val array = JSONArray(json)

    return List(array.length()) { i ->
        val o = array.getJSONObject(i)

        Story(
            o.getString("id"),
            o.getString("title"),
            o.getString("category"),
            o.getString("about"),
            o.getString("cast"),
            o.getString("opening")
        )
    }
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val stories = try {
            loadStories(this)
        } catch (e: Exception) {
            emptyList()
        }

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Pink,
                    secondary = Purple,
                    background = Dark,
                    surface = CardDark
                )
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Dark
                ) {
                    Box(Modifier.safeDrawingPadding()) {
                        App(stories)
                    }
                }
            }
        }
    }

    @Composable
    fun App(stories: List<Story>) {

        val prefs = remember {
            getSharedPreferences("dreammate", MODE_PRIVATE)
        }

        var name by remember {
            mutableStateOf(prefs.getString("name", "") ?: "")
        }

        var openId by rememberSaveable {
            mutableStateOf<String?>(null)
        }

        val story = stories.find { it.id == openId }

        when {
            name.isBlank() -> {
                NameScreen {
                    name = it
                    prefs.edit().putString("name", it).apply()
                }
            }

            story != null -> {
                BackHandler {
                    openId = null
                }

                Chat(story, name) {
                    openId = null
                }
            }

            else -> {
                Home(stories) {
                    openId = it
                }
            }
        }
    }

    @Composable
    fun NameScreen(done: (String) -> Unit) {

        var text by rememberSaveable {
            mutableStateOf("")
        }

        Box(
            Modifier
                .fillMaxSize()
                .background(Glow)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                Text(
                    "DREAMMATE ✨",
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    "Your imagination, your world.",
                    color = Color.LightGray,
                    fontSize = 16.sp
                )

                Spacer(Modifier.height(40.dp))

                Text(
                    "What should the characters call you?",
                    color = Color.White,
                    fontSize = 18.sp
                )

                Spacer(Modifier.height(16.dp))

                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(30) },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Enter your name") },
                    singleLine = true
                )

                Spacer(Modifier.height(20.dp))

                Button(
                    onClick = { done(text.trim()) },
                    enabled = text.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Pink
                    )
                ) {
                    Text("Start Your Journey →")
                }
            }
        }
    }

    @Composable
    fun Home(
        stories: List<Story>,
        open: (String) -> Unit
    ) {

        val prefs = remember {
            getSharedPreferences("dreammate", MODE_PRIVATE)
        }

        var query by rememberSaveable {
            mutableStateOf("")
        }

        var filter by rememberSaveable {
            mutableStateOf("All")
        }

        var favs by remember {
            mutableStateOf(
                prefs.getStringSet("favs", emptySet())
                    ?.toSet() ?: emptySet()
            )
        }

        var adult by remember {
            mutableStateOf(
                prefs.getBoolean("adult", false)
            )
        }

        var showAdultDialog by remember {
            mutableStateOf(false)
        }

        val filters = listOf("All", "Favorites") +
            stories.map { it.category }.distinct()

        val shown = stories.filter { s ->

            val matchesSearch =
                s.title.contains(query, true) ||
                s.about.contains(query, true) ||
                s.category.contains(query, true)

            val allowed =
                adult || s.category != "18+ Romance"

            val matchesFilter =
                filter == "All" ||
                (filter == "Favorites" && s.id in favs) ||
                s.category == filter

            matchesSearch && allowed && matchesFilter
        }

        if (showAdultDialog) {
            AlertDialog(
                onDismissRequest = {
                    showAdultDialog = false
                    filter = "All"
                },
                title = {
                    Text("Age Verification")
                },
                text = {
                    Text("Are you 18 years or older?")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            adult = true
                            prefs.edit()
                                .putBoolean("adult", true)
                                .apply()
                            showAdultDialog = false
                        }
                    ) {
                        Text("Yes, I am 18+")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            filter = "All"
                            showAdultDialog = false
                        }
                    ) {
                        Text("No")
                    }
                }
            )
        }

        Column(
            Modifier
                .fillMaxSize()
                .background(Dark)
                .padding(horizontal = 16.dp)
        ) {

            Spacer(Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "DREAMMATE ✨",
                        fontSize = 27.sp,
                        fontWeight = FontWeight.Black,
                        color = Pink
                    )

                    Text(
                        "Stories made for your imagination",
                        fontSize = 12.sp,
                        color = Color.LightGray
                    )
                }

                Text(
                    "♥",
                    fontSize = 30.sp,
                    color = Pink
                )
            }

            Spacer(Modifier.height(22.dp))

            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Glow)
                    .padding(20.dp)
            ) {
                Column {
                    Text(
                        "Welcome to your world! 💜",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        "Discover stories, meet characters and create unforgettable moments.",
                        color = Color.White,
                        fontSize = 14.sp
                    )

                    Spacer(Modifier.height(10.dp))

                    Text(
                        "${stories.size} Stories Available",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text("🔍 Search your favorite stories...")
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )

            Spacer(Modifier.height(14.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filters) { f ->

                    FilterChip(
                        selected = filter == f,
                        onClick = {
                            if (f == "18+ Romance" && !adult) {
                                showAdultDialog = true
                            } else {
                                filter = f
                            }
                        },
                        label = {
                            Text(f)
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Purple,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                "Explore Stories",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Spacer(Modifier.height(12.dp))

            if (shown.isEmpty()) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No stories found 💜\nTry another search or category.",
                        color = Color.LightGray
                    )
                }
            } else {

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 20.dp)
                ) {

                    items(shown, key = { it.id }) { s ->

                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(CardDark)
                                .clickable { open(s.id) }
                                .padding(18.dp)
                        ) {

                            Text(
                                s.category.uppercase(),
                                color = Pink,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(Modifier.height(8.dp))

                            Text(
                                s.title,
                                color = Color.White,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(Modifier.height(8.dp))

                            Text(
                                s.about,
                                color = Color.LightGray,
                                fontSize = 14.sp
                            )

                            Spacer(Modifier.height(12.dp))

                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {

                                Text(
                                    "Read Story →",
                                    color = Pink,
                                    fontWeight = FontWeight.Bold
                                )

                                TextButton(
                                    onClick = {
                                        val updated =
                                            if (s.id in favs) {
                                                favs - s.id
                                            } else {
                                                favs + s.id
                                            }

                                        favs = updated

                                        prefs.edit()
                                            .putStringSet(
                                                "favs",
                                                updated
                                            )
                                            .apply()
                                    }
                                ) {
                                    Text(
                                        if (s.id in favs)
                                            "♥ Saved"
                                        else
                                            "♡ Save",
                                        color = Pink
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun Chat(
        story: Story,
        name: String,
        back: () -> Unit
    ) {

        val prefs = remember {
            getSharedPreferences("dreammate", MODE_PRIVATE)
        }

        var sent by remember(story.id) {
            val a = JSONArray(
                prefs.getString("chat_${story.id}", "[]")
            )

            mutableStateOf(
                List(a.length()) { a.getString(it) }
            )
        }

        var text by rememberSaveable(story.id) {
            mutableStateOf("")
        }

        Column(
            Modifier
                .fillMaxSize()
                .background(Dark)
                .padding(16.dp)
        ) {

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {

                TextButton(onClick = back) {
                    Text("← Back", color = Pink)
                }

                Spacer(Modifier.width(8.dp))

                Text(
                    "DREAMMATE",
                    color = Pink,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
            }

            Spacer(Modifier.height(12.dp))

            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Glow)
                    .padding(18.dp)
            ) {

                Text(
                    story.title,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    story.cast,
                    color = Color.White,
                    fontSize = 13.sp
                )
            }

            Spacer(Modifier.height(14.dp))

            LazyColumn(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                items(
                    story.opening.replace("{user}", name)
                        .split("\n")
                ) { line ->

                    Text(
                        line,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(CardDark)
                            .padding(14.dp),
                        color = Color.White,
                        fontSize = 15.sp
                    )
                }

                items(sent) { message ->

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            message,
                            Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(Glow)
                                .padding(14.dp),
                            color = Color.White
                        )
                    }
                }
            }

            Text(
                "Your messages are saved on this phone. AI replies are not connected yet.",
                color = Color.Gray,
                fontSize = 11.sp,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {

                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.weight(1f),
                    placeholder = {
                        Text("Write your message...")
                    },
                    shape = RoundedCornerShape(16.dp),
                    maxLines = 3
                )

                Spacer(Modifier.width(8.dp))

        
