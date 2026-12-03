val newOrders = orders.filter { it.id !in seenOrderIds }
seenOrderIds = currentIds
if (!initialLoad && newOrders.isNotEmpty()) {
    playOrderAlertSound()
    val latest = newOrders.first()
    uz.rozimbay.taximeter.notifications.OrderNotifier.showNewOrderNotification(
        context = getApplication(),
        orderId = latest.id,
        pickupAddress = latest.pickupAddress,
        approxDistanceKm = latest.approxDistanceKm,
        fareSum = latest.baseOrderSum
    )
}