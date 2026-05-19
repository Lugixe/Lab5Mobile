package ru.mobile.mob5lab

data class Airport(
    val id: Int,
    val iataCode: String,
    val name: String,
    val passengers: Int
)

data class Flight(
    val departureAirport: Airport,
    val arrivalAirport: Airport,
    val isFavorite: Boolean = false
)

// Ключ для уникальности избранного маршрута
fun Flight.getRouteKey(): String = "${departureAirport.iataCode}-${arrivalAirport.iataCode}"