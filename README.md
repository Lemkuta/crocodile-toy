# Crocodile Dentist Toy — Minecraft Java 1.20.1 (Forge 47.x)

ของเล่นจระเข้งับนิ้วแบบเล่นกับเพื่อนได้ วางเป็นบล็อก คลิกขวาเปิด GUI กดฟันทีละซี่ มีฟันอันตราย 1 ซี่ที่สุ่มโดย Server

> **สถานะ:** โปรเจกต์นี้เป็น Source Code ที่ยัง **ไม่เคยถูก Compile หรือทดสอบในเกมจริง** (ผู้เขียนไม่มีสิทธิ์เข้าถึง Forge Maven / Mojang ในสภาพแวดล้อมที่สร้าง)
> ผ่านการตรวจ Syntax ของ Java ทั้ง 28 ไฟล์แล้ว แต่ยังไม่ได้ตรวจกับ API ของ Forge จริง ถ้า Build แล้วมี Error ให้ส่งข้อความ Error กลับมาแก้ต่อได้เลย

## วิธี Build เป็น JAR

ต้องมี **JDK 17** (Gradle จะโหลด Forge, Minecraft และ Mappings ให้เองครั้งแรก ใช้เวลาหลายนาทีและต้องต่ออินเทอร์เน็ต)

```bash
# Linux / macOS
./gradlew build
# Windows
gradlew.bat build
```

ไฟล์ที่ได้อยู่ที่ `build/libs/CrocodileDentistToy-1.0.0.jar` (ใช้ไฟล์ที่ไม่มี `-sources`/`-slim` ต่อท้าย) วางลงโฟลเดอร์ `mods/` ของ Minecraft 1.20.1 + Forge 47.x

**ไม่อยากติดตั้งอะไรเลย:** อัปโหลดโฟลเดอร์นี้ขึ้น GitHub แล้วเปิดแท็บ *Actions* → workflow `Build mod JAR` จะ Build ให้ แล้วโหลด JAR จาก *Artifacts* (ไฟล์ `.github/workflows/build.yml`)

คำสั่งอื่น: `./gradlew runClient` (เปิดเกมทดสอบ), `./gradlew runServer` (Dedicated Server ทดสอบ)

## วิธีเล่น
1. หาไอเทม **ตุ๊กตาจระเข้งับนิ้ว** ในแท็บ Creative "Crocodile Dentist Toy" (หรือคราฟต์: Lime Dye x6 + Bone x2 + Slime Ball x1)
2. คลิกขวาบนพื้นเพื่อวาง จระเข้จะหันหน้าเข้าหาผู้วาง
3. คลิกขวาที่จระเข้เพื่อเปิด GUI ชี้เมาส์ที่ฟัน (ฟันเรืองสีเหลือง) แล้วคลิกซ้ายเพื่อกด
4. ใครกดโดนฟันอันตราย: ล็อกเกมทันที → จระเข้พุ่งงับหน้าคนนั้น → ฟ้าผ่า (เอฟเฟกต์ภาพล้วน) → ตัวละครดำ 10 วินาที → จระเข้กลับที่ → ฟันเด้งกลับทีละซี่ → สุ่มฟันใหม่ → เล่นรอบต่อไปได้เลย ไม่ต้องเก็บ/วางใหม่ ไม่ต้องปิด GUI
5. ทุบ (เก็บกลับเป็นไอเทม) ได้เมื่อไม่มีใครเปิด GUI และไม่อยู่ระหว่าง Animation

## Config
`config/crocodiledentist-common.toml`: `soundVolume` (0–2), `blackoutSeconds`, `visualLightning`, `maxPlayDistance`

## สถาปัตยกรรม
| ส่วน | คลาส |
|---|---|
| Mod / Registry | `CrocodileDentistMod`, `CrocodileSoundRegistry`, `CrocodileConfig` |
| บล็อก / ไอเทม | `CrocodileToyBlock`, `CrocodileToyBlockEntity`, `CrocodileToyItem` |
| Game (เฉพาะ Server) | `CrocodileGameState` (READY→PLAYING→BITING→RETURNING→RESETTING), `CrocodileGameManager`, `CrocodileRandomizer`, `CrocodileResetManager`, `CrocodileEffectManager`, `CrocodileGameEvents` |
| Network | `CrocodileNetworkHandler`, `PressToothPacket`, `ViewPacket` (C2S), `OpenScreenPacket`, `BlackoutPacket` (S2C) |
| Client | `CrocodileModel`, `CrocodileBox`, `CrocodileAnimation`, `CrocodileToyRenderer`, `CrocodileItemRenderer`, `CrocodileScreen`, `CrocodileToothHitbox`, `BlackoutBufferSource`, `ClientBlackoutTracker` |

หลักการสำคัญ
- **Server เป็นผู้ตัดสินทุกอย่าง** สุ่มฟัน ตรวจการกด และเปลี่ยนสถานะ ฟันอันตรายไม่ถูกส่งไปให้ Client จนกว่าจะเริ่มงับ (กันโกง)
- Server ประมวลผล Packet ทีละตัวในเธรดหลัก จึงกดซ้ำ/กดพร้อมกันไม่ได้ (ฟันที่ถูกกดแล้วและสถานะที่ล็อกจะถูกปฏิเสธ)
- Client ไม่ได้รับ Animation เป็น Packet: คำนวณจาก `(สถานะที่ซิงก์, tick นับจากเริ่มสถานะ)` ค่าตาม Timeline เดียวกับที่ Server ใช้เล่นเสียง (`CrocodileGameManager`) เสียงงับจึงตรงจังหวะปากปิด
- ตัวละครดำเป็น **การเรนเดอร์ฝั่ง Client เท่านั้น** ไม่แตะ HP/Attribute/ไอเทม ฟ้าผ่าใช้ `LightningBolt` แบบ `visualOnly` (ไม่ไฟไหม้ ไม่ดาเมจ)
- โมเดลเป็น **ทรงบล็อกเหลี่ยมสไตล์ Minecraft น่ารักๆ ตามภาพอ้างอิง** ประกอบจากกล่อง (`CrocodileBox`, 1 voxel = 1/32 บล็อก) ไม่มีเมชโค้ง: ถาดขากรรไกรล่างขอบเขียวมุมตัด พื้นแดงยกนูน แท่นลิ้นแดงเป็นขั้น ฟันล่าง 12 ซี่ทรงสั้นป้อม (กว้าง 3 สูง 4 voxel) ฟันบนสั้นๆ 13 ซี่ เพดานปากแดงสด ตากลมแบนบนหน้าผาก (ตาขาว รูม่านตาดำใหญ่ มีประกายตา) ปุ่มบานพับแปดเหลี่ยม ตัวอ้วนกลม ขาหน้า/หลังก้อนมีนิ้ว 3 นิ้ว หางสั้นม้วนเล็กน้อย **เงาลงในโมเดลเอง** (ด้านบนสว่าง ด้านข้างเข้มขึ้น ขอบล่างมืดเหมือน AO และตามองศาของปากที่อ้า) พร้อมเงาเบาๆ บนพื้นใต้ตัว
- ตารางกล่องใน `CrocodileModel` สร้างจาก `tools/model_spec.py` (`python3 tools/model_spec.py java` พิมพ์ตารางกล่อง, `python3 tools/model_spec.py preview out.png` เรนเดอร์ภาพพรีวิว 4 มุมด้วย Palette และการลงเงาชุดเดียวกับในเกม)

## สร้าง Texture / เสียงใหม่
`python3 tools/generate_assets.py` (ต้องมี numpy, Pillow, scipy, ffmpeg+libvorbis) จะเขียนทับ `textures/entity/crocodile.png` และ `sounds/*.ogg` ทั้ง 11 ไฟล์ ลำดับสีใน Palette ต้องตรงกับค่าคงที่ใน `CrocodileModel`

## รายการทดสอบ (ยังไม่ได้ทดสอบ — ติ๊กเองหลัง Build)
- [ ] เปิดเกม Forge 1.20.1 ได้ · [ ] วาง/ทุบเก็บคืนได้ · [ ] โมเดลและ Texture ดูถูกต้อง
- [ ] GUI ชี้/Highlight/กดฟันได้ · [ ] มีเสียงทุกครั้งที่กด · [ ] ฟันอันตรายสุ่มใหม่ทุกรอบ
- [ ] กดโดนฟันอันตราย → งับ/ฟ้าผ่า/ดำ 10 วิ/กลับสภาพเดิม · [ ] จระเข้กลับตำแหน่งเดิม
- [ ] ฟันเด้งกลับ + เริ่มรอบใหม่อัตโนมัติ · [ ] LAN / Multiplayer · [ ] Dedicated Server
