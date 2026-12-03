# Google Play Store Listing — OBD Monitor

Package ID: `com.siwanonts.obdmonitor`
Category: Auto & Vehicles
Developer contact: `siwanont1@gmail.com`
Privacy policy: https://siwanont.fyi/privacy-policy?app=obdmonitor

## ภาษาไทย (th-TH)

**ชื่อแอป:** OBD Monitor

**คำอธิบายสั้น:** ดูข้อมูลรถผ่าน Bluetooth OBD2 พร้อมแบตเตอรี่ ความเร็ว และลมยาง

**คำอธิบายแบบเต็ม:**

OBD Monitor ช่วยอ่านข้อมูลรถผ่านอะแดปเตอร์ ELM327 แบบ Bluetooth Classic ที่จับคู่กับโทรศัพท์แล้ว แสดงค่าที่รถตอบกลับในหน้าข้อมูลที่อ่านง่าย และบันทึกข้อมูลออกเป็น JSON ได้เมื่อคุณต้องการ

คุณสมบัติ

• เลือกโปรไฟล์ ORA Good Cat หรือ OBD มาตรฐานก่อนเชื่อมต่อ
• โปรไฟล์ ORA แสดงระดับและสุขภาพแบตเตอรี่ พลังงานคงเหลือ แรงดันและกระแสแบตเตอรี่ อุณหภูมิ ความเร็ว เลขไมล์ แรงดันเซลล์ และลมยาง เมื่อรถตอบค่าเหล่านั้น
• โปรไฟล์ OBD มาตรฐานอ่านค่าพื้นฐานที่รถรองรับ เช่น ความเร็ว แรงดันโมดูลควบคุม และอุณหภูมิ
• เก็บประวัติสุขภาพแบตเตอรี่ไว้ในเครื่อง และส่งออกค่าล่าสุด ประวัติ และคำตอบ OBD ดิบเป็นไฟล์ JSON
• ไม่มีบัญชี โฆษณา หรือการส่งข้อมูลรถไปยังเซิร์ฟเวอร์ของผู้พัฒนา

การใช้งานต้องมีอะแดปเตอร์ ELM327 Bluetooth Classic ที่ใช้งานได้และจับคู่กับ Android แล้ว แอปไม่รองรับอะแดปเตอร์ BLE หรือ Wi-Fi ในเวอร์ชันนี้ ความเข้ากันได้และค่าที่อ่านได้ขึ้นอยู่กับรุ่นรถ อะแดปเตอร์ และการตอบกลับของระบบ OBD โปรไฟล์ OBD มาตรฐานอาจไม่แสดงค่าแบตเตอรี่ของรถ EV

แอปนี้พัฒนาอย่างอิสระ ไม่ใช่แอปอย่างเป็นทางการของผู้ผลิตรถ ควรตรวจสอบข้อมูลสำคัญกับหน้าจอหรือคู่มือรถ และใช้งานแอปเมื่อจอดรถอย่างปลอดภัย

## English (en-US)

**App name:** OBD Monitor

**Short description:** Read vehicle data over Bluetooth OBD2, including battery and tyre readings

**Full description:**

OBD Monitor reads vehicle information from a paired ELM327 Bluetooth Classic adapter. View available readings in a clear dashboard and export a JSON snapshot when you choose.

Features

• Choose the ORA Good Cat or standard OBD profile before connecting.
• The ORA profile can display battery state of charge and health, remaining energy, high-voltage readings, temperatures, speed, odometer, cell voltages, and tyre pressures when the vehicle responds.
• The standard OBD profile reads supported basic values such as speed, control-module voltage, and temperatures.
• Keep a local battery-health history and export current readings, history, and raw OBD responses to JSON.
• No account, ads, or developer-operated vehicle-data server.

A compatible ELM327 Bluetooth Classic adapter must be paired with your Android device. BLE and Wi-Fi adapters are not supported in this version. Available data depends on the vehicle, adapter, and OBD responses. Standard OBD does not guarantee EV battery readings.

This is an independent app and is not an official app of any vehicle manufacturer. Confirm important information with your vehicle's display or manual, and use the app only when safely parked.

## Release notes (1.0.0)

**ไทย:** รุ่นแรกสำหรับ Google Play: อ่านข้อมูลผ่าน Bluetooth OBD2, โปรไฟล์ ORA Good Cat และ OBD มาตรฐาน, ประวัติ SoH และส่งออก JSON

**English:** Initial Google Play release with Bluetooth OBD2 readings, ORA Good Cat and standard OBD profiles, SoH history, and JSON export.
