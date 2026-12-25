# Santos IR

Lightweight (~29 KB) pure-Java Android IR remote app built for the **Samsung Galaxy Tab 3 10.1 Wi-Fi (`GT-P5210` / `santos10wifi`)** running **LineageOS 15.1 Go (Android 8.1.0)**.

Talks directly to `/sys/class/sec/sec_ir/ir_send` (no Oreo `android.hardware.ir@1.0-service` HIDL required) with an optional `su -c` fallback.

![Santos IR screenshot](docs/screenshot.png)

## Features

- **Pure Java, zero dependencies, no WebView** — instant launch on 1 GB RAM devices
- **Built-in protocol encoders** (`IrEncoders.java`):
  - NEC (standard 32-bit & extended 16-bit address)
  - Samsung32
  - Sony SIRC (12 / 15 / 20-bit)
  - Philips RC5 (36 kHz Manchester with toggle bit)
  - Panasonic / Kaseikyo (48-bit)
  - Samsung AC (21-byte extended checksummed frames)
  - Midea / Unical AC (48-bit complementary MSB-first checksummed frames)
  - Pronto Hex (`0000 ...`) converter
- **18 built-in device profiles** (`IrDatabase.java`):
  - **TVs:** Samsung, LG, Sony, TCL, Panasonic, Philips, Toshiba, Hisense / Generic NEC
  - **A/C:** Samsung AC, Unical / Midea AC (RG57 / RG10)
  - **Streaming:** Roku, Xiaomi Mi Box / TV
  - **Audio:** Generic Soundbar, Yamaha AV Receiver
  - **Projectors:** Epson, BenQ
  - **Misc:** Generic Oscillating Fan, 24-Key RGB LED Strip
- **Custom / Raw / Pronto Hex tab:** send raw `<freq>,<p0>,<p1>,...` or Pronto Hex codes and save custom buttons (long-press to delete)

## Permissions for `/sys/class/sec/sec_ir/ir_send`

To allow instant direct writes without `su` overhead on LineageOS 15.1 Go, add `/system/etc/init/santos_ir_perms.rc`:

```rc
on boot
    chmod 0666 /sys/class/sec/sec_ir/ir_send
    chmod 0644 /sys/class/sec/sec_ir/ir_send_result
```

## Build

Requires a JDK (8+) and Android SDK (`platforms;android-27` and `build-tools;30.0.3`):

```bash
export ANDROID_SDK_ROOT=/path/to/android-sdk
./build.sh
```

## License

MIT
