"""Hardware competition classifier, exclusion filter, and relevance scorer."""
from __future__ import annotations

EXCLUSION_KEYWORDS = [
    "software-only hackathon",
    "software only hackathon",
    "general internship",
    "research internship",
    "foreign exchange program",
    "industrial visit",
    "paid-entry only",
    "raffle",
    "sweepstakes",
    "lucky draw",
    "random giveaway",
    "web3 only",
]

CATEGORY_RULES: list[tuple[str, list[str]]] = [
    ("Semiconductor", ["semiconductor", "asic", "fpga", "chip design", "rtl", "verilog", "risc-v", "tapeout", "vlsi"]),
    ("PCB Design", ["pcb", "kicad", "altium", "gerber", "layout contest", "printed circuit"]),
    ("Robotics", ["robotics", "robot", "autonomous", "drone", "uav", "rover", "ros2", "actuator"]),
    ("RF & Instrumentation", ["rf ", "antenna", "microwave", "sdr", "oscilloscope", "spectrum", "instrumentation", "radar"]),
    ("Analog & Power", ["analog", "power electronics", "bms", "inverter", "mppt", "buck converter", "gan", "sic"]),
    ("Sensors & Automation", ["sensor", "industrial automation", "plc", "iiot", "predictive maintenance", "actuator"]),
    ("Edge AI & TinyML", ["tinyml", "edge ai", "physical ai", "neural processing", "ai inference", "npu"]),
    ("IoT & AIoT", ["iot", "aiot", "lorawan", "matter", "ble ", "esp32", "smart grid", "connected device"]),
    ("Embedded Systems", ["embedded", "stm32", "arduino", "nordic", "nrf", "renesas", "microcontroller", "firmware", "zephyr", "rtos"]),
    ("Maker & Open Hardware", ["maker", "open hardware", "oshw", "hackaday", "element14", "diy electronics"]),
]

TECH_TOKENS = [
    "STM32", "ESP32", "nRF52", "nRF53", "nRF54", "Arduino", "Raspberry Pi", "RP2040", "RP2350",
    "FPGA", "RISC-V", "KiCad", "Altium", "LoRaWAN", "BLE", "MQTT", "ROS2", "Zephyr", "FreeRTOS",
    "TinyML", "Edge AI", "Renesas", "Qualcomm", "NXP", "Nordic", "Infineon", "TI", "Analog Devices",
    "PCB", "BMS", "CAN Bus", "Matter"
]


def should_exclude(text: str) -> tuple[bool, str | None]:
    low = text.lower()
    for kw in EXCLUSION_KEYWORDS:
        if kw in low:
            return True, f"Excluded by rule: '{kw}'"
    return False, None


def classify_categories(text: str) -> tuple[str, list[str]]:
    low = text.lower()
    matched: list[str] = []
    for cat, keywords in CATEGORY_RULES:
        if any(k in low for k in keywords):
            matched.append(cat)
    if not matched:
        return "Embedded Systems", ["Embedded Systems"]
    return matched[0], matched


def extract_technologies(text: str) -> list[str]:
    low = text.lower()
    return [tok for tok in TECH_TOKENS if tok.lower() in low]


def is_hardware_relevant(text: str) -> bool:
    low = text.lower()
    hw_signals = [
        "hardware", "embedded", "pcb", "robotics", "sensor", "iot", "microcontroller",
        "fpga", "stm32", "arduino", "renesas", "nordic", "semiconductor", "dev kit",
        "development board", "power electronics", "rf ", "antenna", "circuit"
    ]
    return any(sig in low for sig in hw_signals)
