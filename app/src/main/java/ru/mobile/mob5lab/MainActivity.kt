package ru.mobile.mob5lab

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val repository = FlightRepository(applicationContext)
        val preferences = UserPreferencesRepository(applicationContext)
        val factory = FlightViewModelFactory(repository, preferences)

        setContent {
            MaterialTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    FlightApp(factory)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlightApp(factory: FlightViewModelFactory) {
    val viewModel: FlightViewModel = viewModel(factory = factory)

    val query by viewModel.searchQuery.collectAsState()
    val autocomplete by viewModel.autocompleteResults.collectAsState()
    val flights by viewModel.displayedFlights.collectAsState()
    val selectedAirport by viewModel.selectedAirport.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Flight Search", color = Color.White) },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF1565C0))
        )

        OutlinedTextField(
            value = query,
            onValueChange = { viewModel.updateSearchQuery(it) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            placeholder = { Text("Enter departure airport") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear")
                    }
                }
            },
            singleLine = true,
            shape = MaterialTheme.shapes.large
        )


        if (autocomplete.isNotEmpty()) {

            LazyColumn(modifier = Modifier.padding(horizontal = 16.dp)) {
                items(autocomplete) { airport ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.selectAirport(airport) }
                            .padding(vertical = 12.dp)
                    ) {
                        Text(text = airport.iataCode, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = airport.name, color = Color.Gray)
                    }
                }
            }
        } else {

            val title = if (query.isBlank()) "Favorite routes"
            else if (selectedAirport != null) "Flights from ${selectedAirport!!.iataCode}"
            else ""

            if (title.isNotEmpty() && flights.isNotEmpty()) {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            if (query.isBlank() && flights.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No favorite routes yet.\nSearch for an airport to get started!",
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                }
            } else {

                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(flights) { flight ->
                        FlightCard(flight = flight, onFavoriteClick = { viewModel.toggleFavorite(flight) })
                    }
                }
            }
        }
    }
}

@Composable
fun FlightCard(flight: Flight, onFavoriteClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF3F3F6))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "DEPART", fontSize = MaterialTheme.typography.labelSmall.fontSize, color = Color.Gray)
                Row {
                    Text(text = flight.departureAirport.iataCode, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = flight.departureAirport.name, color = Color.DarkGray)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = "ARRIVE", fontSize = MaterialTheme.typography.labelSmall.fontSize, color = Color.Gray)
                Row {
                    Text(text = flight.arrivalAirport.iataCode, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = flight.arrivalAirport.name, color = Color.DarkGray)
                }
            }
            IconButton(onClick = onFavoriteClick) {
                Icon(
                    imageVector = if (flight.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = "Favorite",
                    tint = if (flight.isFavorite) Color(0xFFB86E00) else Color.Gray
                )
            }
        }
    }
}