package com.codexrakib.webscraping.data

import com.codexrakib.webscraping.model.GadgetProduct
import com.codexrakib.webscraping.model.PriceHistoryPoint
import com.codexrakib.webscraping.model.PriceHistorySummary
import com.codexrakib.webscraping.model.ProductSpec
import com.codexrakib.webscraping.model.ProductSpecGroup
import kotlin.math.roundToInt

fun specsForProduct(productId: String): List<ProductSpecGroup> = when (productId) {
    "iphone-16-pro-256" -> listOf(
        ProductSpecGroup(
            "Display",
            listOf(
                ProductSpec("Screen Size", "6.3-inch Super Retina XDR OLED"),
                ProductSpec("Refresh Rate", "120Hz ProMotion LTPO (1-120Hz)"),
                ProductSpec("Peak Brightness", "2000 nits (Outdoor)"),
                ProductSpec("Protection", "Latest-generation Ceramic Shield"),
            ),
        ),
        ProductSpecGroup(
            "Performance & Storage",
            listOf(
                ProductSpec("Chipset", "Apple A18 Pro (3nm)"),
                ProductSpec("CPU / GPU", "6-Core CPU • 6-Core GPU • 16-Core Neural Engine"),
                ProductSpec("RAM / Storage", "8GB RAM • 256GB NVMe"),
                ProductSpec("OS", "iOS 18"),
            ),
        ),
        ProductSpecGroup(
            "Camera",
            listOf(
                ProductSpec("Main", "48MP Fusion (f/1.78, Sensor-shift OIS)"),
                ProductSpec("Ultra-Wide", "48MP Ultra-Wide (f/2.2, Macro)"),
                ProductSpec("Telephoto", "12MP 5x Tetraprism Optical Zoom"),
                ProductSpec("Video", "4K Dolby Vision up to 120fps"),
            ),
        ),
        ProductSpecGroup(
            "Battery & Connectivity",
            listOf(
                ProductSpec("Charging", "USB-C (USB 3, 10Gbps) • MagSafe 25W"),
                ProductSpec("Network", "5G • Wi-Fi 7 • Bluetooth 5.3"),
                ProductSpec("Build", "Grade 5 Titanium • IP68 Water Resistant"),
            ),
        ),
    )

    "galaxy-s24-ultra-256" -> listOf(
        ProductSpecGroup(
            "Display",
            listOf(
                ProductSpec("Screen Size", "6.8-inch Dynamic LTPO AMOLED 2X"),
                ProductSpec("Resolution", "3120 × 1440 (QHD+) • 120Hz"),
                ProductSpec("Brightness", "2600 nits Peak"),
                ProductSpec("Protection", "Corning Gorilla Armor (Anti-reflective)"),
            ),
        ),
        ProductSpecGroup(
            "Performance & S-Pen",
            listOf(
                ProductSpec("Processor", "Snapdragon 8 Gen 3 for Galaxy (4nm)"),
                ProductSpec("RAM / Storage", "12GB LPDDR5X • 256GB UFS 4.0"),
                ProductSpec("Stylus", "Integrated Bluetooth S-Pen"),
            ),
        ),
        ProductSpecGroup(
            "Camera",
            listOf(
                ProductSpec("Main", "200MP Wide (OIS, Laser AF)"),
                ProductSpec("Telephoto", "50MP 5x Periscope + 10MP 3x Optical"),
                ProductSpec("Ultra-Wide", "12MP (120° FOV)"),
            ),
        ),
        ProductSpecGroup(
            "Battery & Build",
            listOf(
                ProductSpec("Battery", "5000mAh • 45W Wired • 15W Wireless"),
                ProductSpec("Build", "Titanium Frame • IP68 Rated"),
            ),
        ),
    )

    "apple-watch-s10-46" -> listOf(
        ProductSpecGroup(
            "Display & Case",
            listOf(
                ProductSpec("Case Size", "46mm Jet Black Aluminum (9.7mm Thin)"),
                ProductSpec("Display", "Wide-Angle LTPO3 OLED Always-On (2000 nits)"),
                ProductSpec("Water Resistance", "50m Swimproof (WR50) + IP6X Dust"),
            ),
        ),
        ProductSpecGroup(
            "Health & Sensors",
            listOf(
                ProductSpec("Sensors", "ECG, Optical Heart Rate, SpO2, Temp, Depth Gauge"),
                ProductSpec("Chip", "Apple S10 SiP (Dual-core 64-bit)"),
                ProductSpec("Battery", "Up to 18h (36h Low Power) • Fast Charge 0-80% in 30m"),
            ),
        ),
    )

    "galaxy-watch-7-44" -> listOf(
        ProductSpecGroup(
            "Display & Design",
            listOf(
                ProductSpec("Size", "44mm Armor Aluminum Case"),
                ProductSpec("Display", "1.5-inch Super AMOLED (480 × 480)"),
                ProductSpec("Glass", "Sapphire Crystal • 5ATM + IP68 + MIL-STD-810H"),
            ),
        ),
        ProductSpecGroup(
            "Hardware & Tracking",
            listOf(
                ProductSpec("Processor", "Exynos W1000 (3nm Penta-Core)"),
                ProductSpec("Memory", "2GB RAM • 32GB Storage"),
                ProductSpec("GPS & Battery", "Dual-Frequency L1+L5 GPS • 425mAh"),
            ),
        ),
    )

    "airpods-pro-2-usbc" -> listOf(
        ProductSpecGroup(
            "Audio & Chip",
            listOf(
                ProductSpec("Processor", "Apple H2 Headphone Chip + U1 Case Chip"),
                ProductSpec("Noise Control", "Active Noise Cancellation + Adaptive Transparency"),
                ProductSpec("Spatial Audio", "Personalized Spatial Audio with Head Tracking"),
            ),
        ),
        ProductSpecGroup(
            "Battery & Case",
            listOf(
                ProductSpec("Listening Time", "Up to 6 hrs (ANC On) • 30 hrs with Case"),
                ProductSpec("Charging", "USB-C, MagSafe, Qi, Apple Watch Charger"),
                ProductSpec("Protection", "IP54 Dust, Sweat & Water Resistant (Buds & Case)"),
            ),
        ),
    )

    "sony-wh-1000xm5" -> listOf(
        ProductSpecGroup(
            "Sound & ANC",
            listOf(
                ProductSpec("Drivers", "30mm Precision-Engineered Carbon Fiber"),
                ProductSpec("ANC Processors", "Integrated Processor V1 + HD QN1 (8 Mics)"),
                ProductSpec("Codecs", "LDAC, AAC, SBC • DSEE Extreme"),
            ),
        ),
        ProductSpecGroup(
            "Battery & Comfort",
            listOf(
                ProductSpec("Battery Life", "Up to 30 hrs (ANC On) • 40 hrs (ANC Off)"),
                ProductSpec("Fast Charge", "3 min USB-PD charge = 3 hrs playback"),
                ProductSpec("Connectivity", "Bluetooth 5.2 Multipoint + 3.5mm Wired"),
            ),
        ),
    )

    "macbook-air-m3-13" -> listOf(
        ProductSpecGroup(
            "Processor & Memory",
            listOf(
                ProductSpec("Chip", "Apple M3 (8-Core CPU • 8/10-Core GPU • 16-Core Neural)"),
                ProductSpec("Memory", "16GB Unified Memory"),
                ProductSpec("Storage", "256GB PCIe NVMe SSD"),
            ),
        ),
        ProductSpecGroup(
            "Display, Ports & Battery",
            listOf(
                ProductSpec("Display", "13.6-inch Liquid Retina (2560 × 1664, 500 nits)"),
                ProductSpec("Ports", "MagSafe 3, 2x Thunderbolt / USB 4, 3.5mm Jack"),
                ProductSpec("Wireless & Battery", "Wi-Fi 6E • Bluetooth 5.3 • Up to 18 hrs"),
                ProductSpec("Weight", "1.24 kg Fanless Aluminum Unibody"),
            ),
        ),
    )

    "asus-vivobook-15-x1504za" -> listOf(
        ProductSpecGroup(
            "Processor & Memory",
            listOf(
                ProductSpec("Processor", "Intel Core i5-1235U (10-Core • Up to 4.4GHz)"),
                ProductSpec("Memory", "8GB DDR4 (Upgradable)"),
                ProductSpec("Storage", "512GB M.2 NVMe PCIe 3.0 SSD"),
            ),
        ),
        ProductSpecGroup(
            "Display, Ports & Battery",
            listOf(
                ProductSpec("Display", "15.6-inch FHD (1920 × 1080) Anti-Glare LED"),
                ProductSpec("Ports", "USB 3.2 Type-C, 2x USB-A, HDMI 1.4, Audio Jack"),
                ProductSpec("Battery & Weight", "42Wh 3-Cell • 1.70 kg"),
            ),
        ),
    )

    "lenovo-ideapad-slim-3-15" -> listOf(
        ProductSpecGroup(
            "Processor & Memory",
            listOf(
                ProductSpec("Processor", "AMD Ryzen 5 7520U (4-Core / 8-Thread)"),
                ProductSpec("Memory", "16GB LPDDR5-5500 Onboard"),
                ProductSpec("Storage", "512GB M.2 PCIe 4.0 NVMe SSD"),
            ),
        ),
        ProductSpecGroup(
            "Display, Ports & Battery",
            listOf(
                ProductSpec("Display", "15.6-inch FHD IPS (300 nits, Anti-Glare)"),
                ProductSpec("Ports", "USB-C (PD + DP), 2x USB 3.2, HDMI, SD Card Reader"),
                ProductSpec("Battery & Weight", "47Wh Rapid Charge • 1.62 kg"),
            ),
        ),
    )

    "anker-737-powerbank" -> listOf(
        ProductSpecGroup(
            "Capacity & Output",
            listOf(
                ProductSpec("Capacity", "24,000mAh (86.4Wh Airline-Safe)"),
                ProductSpec("Max Output", "140W USB-C PD 3.1 Bi-Directional"),
                ProductSpec("Ports", "2x USB-C (Up to 140W) + 1x USB-A (18W)"),
            ),
        ),
        ProductSpecGroup(
            "Smart Features",
            listOf(
                ProductSpec("Display", "Smart TFT Digital Wattage & Remaining Time"),
                ProductSpec("Safety", "ActiveShield 2.0 Real-Time Temperature Monitoring"),
            ),
        ),
    )

    "jbl-flip-6" -> listOf(
        ProductSpecGroup(
            "Audio & Drivers",
            listOf(
                ProductSpec("Output Power", "20W RMS Woofer + 10W RMS Tweeter (30W Total)"),
                ProductSpec("Frequency Response", "63Hz – 20kHz"),
                ProductSpec("Pairing", "Bluetooth 5.1 + PartyBoost Multi-Speaker"),
            ),
        ),
        ProductSpecGroup(
            "Battery & Durability",
            listOf(
                ProductSpec("Battery", "4800mAh • Up to 12 hrs Playtime"),
                ProductSpec("Protection", "IP67 Waterproof & Dustproof"),
            ),
        ),
    )

    "ipad-air-m2-11" -> listOf(
        ProductSpecGroup(
            "Display & Design",
            listOf(
                ProductSpec("Display", "11-inch Liquid Retina IPS (2360 × 1640, 500 nits)"),
                ProductSpec("Stylus Support", "Apple Pencil Pro & Apple Pencil (USB-C)"),
                ProductSpec("Security", "Touch ID in Top Power Button"),
            ),
        ),
        ProductSpecGroup(
            "Chip, Storage & Camera",
            listOf(
                ProductSpec("Processor", "Apple M2 (8-Core CPU • 9-Core GPU)"),
                ProductSpec("RAM / Storage", "8GB RAM • 128GB Storage"),
                ProductSpec("Cameras", "12MP Wide Rear • Landscape 12MP Ultra-Wide Front"),
                ProductSpec("Connectivity", "Wi-Fi 6E • USB-C (10Gbps)"),
            ),
        ),
    )

    "dji-osmo-action-4" -> listOf(
        ProductSpecGroup(
            "Sensor & Video",
            listOf(
                ProductSpec("Sensor", "1/1.3-inch CMOS • f/2.8 • 155° FOV"),
                ProductSpec("Video Recording", "4K up to 120fps • 10-bit D-Log M"),
                ProductSpec("Stabilization", "RockSteady 3.0+ & 360° HorizonSteady"),
            ),
        ),
        ProductSpecGroup(
            "Battery & Durability",
            listOf(
                ProductSpec("Waterproof", "18m without case • 60m with waterproof case"),
                ProductSpec("Battery", "1770mAh Extreme Battery (Up to 160 mins)"),
            ),
        ),
    )

    "sony-ps5-slim-1tb" -> listOf(
        ProductSpecGroup(
            "Compute & Storage",
            listOf(
                ProductSpec("CPU / GPU", "AMD Zen 2 8-Core • RDNA 2 (10.28 TFLOPS)"),
                ProductSpec("Memory", "16GB GDDR6 (448 GB/s)"),
                ProductSpec("Storage", "1TB Custom PCIe 4.0 NVMe SSD"),
            ),
        ),
        ProductSpecGroup(
            "Output & Extras",
            listOf(
                ProductSpec("Video Output", "HDMI 2.1 • 4K up to 120Hz / 8K • VRR"),
                ProductSpec("Optical Drive", "Detachable Ultra HD Blu-ray Disc Drive"),
                ProductSpec("Controller", "DualSense Wireless Controller (Haptic + Adaptive Triggers)"),
            ),
        ),
    )

    "tplink-archer-ax55" -> listOf(
        ProductSpecGroup(
            "Wi-Fi & Speed",
            listOf(
                ProductSpec("Standard", "Wi-Fi 6 (802.11ax) AX3000 Dual-Band"),
                ProductSpec("5 GHz / 2.4 GHz", "2402 Mbps (160MHz) + 574 Mbps"),
                ProductSpec("Antennas", "4x Fixed High-Performance External Antennas"),
            ),
        ),
        ProductSpecGroup(
            "Hardware & Ports",
            listOf(
                ProductSpec("Ethernet", "1x Gigabit WAN + 4x Gigabit LAN"),
                ProductSpec("USB Port", "1x USB 3.0 (Media/FTP/Samba Sharing)"),
                ProductSpec("Technologies", "OFDMA, MU-MIMO, Beamforming, HomeShield, OneMesh"),
            ),
        ),
    )

    "logitech-mx-master-3s-mouse" -> listOf(
        ProductSpecGroup(
            "Sensor & Tracking",
            listOf(
                ProductSpec("Sensor", "Darkfield High Precision Optical"),
                ProductSpec("DPI Range", "200 – 8,000 DPI (Tracks on Glass)"),
                ProductSpec("Buttons", "7 Buttons + MagSpeed Electromagnetic Wheel"),
            ),
        ),
        ProductSpecGroup(
            "Connectivity & Battery",
            listOf(
                ProductSpec("Wireless", "Bluetooth Low Energy + Logi Bolt USB Receiver"),
                ProductSpec("Battery Life", "Up to 70 days on full charge (USB-C)"),
                ProductSpec("Compatibility", "Windows, macOS, Linux, iPadOS"),
            ),
        ),
    )

    "keychron-k2-pro-keyboard" -> listOf(
        ProductSpecGroup(
            "Layout & Switches",
            listOf(
                ProductSpec("Layout", "75% Compact (84 Keys), QMK/VIA Programmable"),
                ProductSpec("Switches", "Hot-Swappable Mechanical (Keychron K Pro)"),
                ProductSpec("Keycaps", "OSA Profile Double-Shot PBT"),
            ),
        ),
        ProductSpecGroup(
            "Connectivity & Build",
            listOf(
                ProductSpec("Connectivity", "Bluetooth 5.1 (3 Devices) + USB-C Wired"),
                ProductSpec("Battery", "4,000mAh Li-Polymer (Up to 300 hrs backlight off)"),
                ProductSpec("Frame", "CNC Aluminum + Sound Absorbing Foam"),
            ),
        ),
    )

    else -> emptyList()
}

internal fun priceHistoryForProduct(product: GadgetProduct): PriceHistorySummary? {
    val currentLow = product.lowestAvailableOffer(includeDelivery = false)?.priceBdt ?: return null
    val currentHigh = product.highestAvailableOffer(includeDelivery = false)?.priceBdt ?: currentLow
    val spread = (currentHigh - currentLow).coerceAtLeast((currentLow * 0.06f).roundToInt())

    val thirtyDayHigh = (currentLow + spread).coerceAtLeast(currentLow + 500)
    val thirtyDayLow = (currentLow - (spread * 0.15f).roundToInt()).coerceAtLeast(1000)

    val multipliers = listOf(0.85f, 0.70f, 0.45f, 0.60f, 0.25f, 0.0f)
    val labels = listOf("-25d", "-20d", "-15d", "-10d", "-5d", "Today")
    val points = labels.indices.map { i ->
        val label = labels[i]
        val factor = multipliers[i]
        val raw = currentLow + (spread * factor).roundToInt()
        val rounded = ((raw + 49) / 50) * 50
        PriceHistoryPoint(
            label = label,
            priceBdt = if (label == "Today") currentLow else rounded,
        )
    }

    val avg = (points.sumOf { it.priceBdt } / points.size)
    return PriceHistorySummary(
        thirtyDayLowBdt = points.minOf { it.priceBdt }.coerceAtMost(thirtyDayLow),
        thirtyDayAvgBdt = avg,
        thirtyDayHighBdt = points.maxOf { it.priceBdt }.coerceAtLeast(thirtyDayHigh),
        recentPoints = points,
    )
}
