# Wraith (Minecraft 1.21.11 / Fabric client mod)

ชุด cheat ฝั่ง client สำหรับ Minecraft 1.21.11 — มี KillAura แบบ silent aim, movement assists, auto totem/armor, scaffold, fullbright และ panel เปิด/ปิดโมดูล

## ต้องมีอะไรบ้าง
- Minecraft **1.21.11**
- Fabric Loader **0.20.1** ขึ้นไป
- Fabric API **0.141.6+1.21.11**
- วาง `wraith-1.4.0.jar` ไว้ในโฟลเดอร์ `mods/`

## วิธี build
build ผ่าน GitHub Actions เท่านั้น (`.github/workflows/build.yml`):
- push ขึ้น `main` → build + artifact `wraith-jar`
- `Actions → build → Run workflow` → build + GitHub Release `v1.4.0-buildN` พร้อมไฟล์ `wraith-1.4.0.jar`

## UI (v1.4.0 — Wurst-style)
- เปิด/ปิด panel ด้วย `Right Shift` (เปลี่ยนปุ่มได้ที่ Options → Controls → Key Binds → หมวด Wraith)
- โมดูลแยกเป็น**หน้าต่างลอยตามหมวด** (Combat / Movement / Player / World / Render) — ลากที่แถบชื่อเพื่อย้าย, คลิก `[-]` / `[+]` เพื่อย่อ/ขยาย, เลื่อนล้อเมาส์ในรายการเพื่อ scroll
- **LMB** ในการ์ดโมดูล = เปิด/ปิด (ช่อง checkbox + พื้นสีม่วง = เปิด), **RMB** = ตั้งปุ่ม toggle (กด ESC = ล้าง)
- **ตั้งค่าทุกโมดูลได้ใน UI**: คลิก `>` ข้างชื่อโมดูลเพื่อกางแผง settings — boolean เป็น checkbox (คลิกเพื่อสลับ), ค่าตัวเลขเป็น slider (ลากเมาส์), **RMB ที่แถว setting = คืนค่า default**
- แต่ละแถวโชว์ปุ่มที่ผูกไว้ (ถ้ามี) — ตำแหน่งหน้าต่าง/สถานะย่อขยาย/pุ่ม/ค่า config เก็บใน `.minecraft/config/wraith.json` (`ui.<Category>.x`, `.y`, `.collapsed`, `key.<Module>`, `<prefix>.<option>`)
- HUD มุมขวาบนโชว์รายการโมดูลที่เปิดอยู่ พร้อมหัวข้อ `WRAITH`

## โมดูล

**Combat**
- `KillAura` — ตีเป้าที่ใกล้ที่สุดในระยะ (ค่าเริ่มต้น 3.2 บล็อก) หมุนเป้าแบบ silent ผ่าน packet แล้วสวิงตาม CPS สุ่ม 8–13
- `TriggerBot` — ตี entity ที่เล็งอยู่ หลัง reaction delay 3 tick + สุ่ม 0–1 tick, รอ attack cooldown ≥ 92%, จำกัด CPS 12
- `Velocity` — ลด/ลบ knockback จาก packet (`velocity.horizontal` / `velocity.vertical` = 0)
- `Reach` — เพิ่ม entity interaction range (`reach.blocks` ค่าเริ่มต้น 3.6, เพดาน 4.5)
- `ArmorBreaker` — ยิง attack packet ใส่เป้าใกล้สุด `breaker.packetsPerTick` ครั้ง/tick (ค่าเริ่มต้น 8, เพดาน 30) ในระยะ 3 บล็อก → ทุก packet เป็น damage event แยก → armor ทุกชิ้นเสีย durability อย่างน้อย 1 ต่อ packet (ก่อนทอย Unbreaking)
- `BowAimbot` — เล็งธนูแบบ silent ไปที่เป้าใกล้สุด (ค่าเริ่มต้น 48 บล็อก), ชดเชยแรงโน้มถ่วง (simulate ความเร็ว 3.0, drag 0.99, gravity 0.05/tick + ความเร็วตัวผู้ยิง), ดึงธนูอัตโนมัติ (`bow.autoUse`) และปล่อยตอน full draw + `bow.releaseMargin` tick (ค่าเริ่มต้น 3, เพดาน 40) → ลูกธนูเป็น crit เต็ม draw ทุกนัด (ค่า config: `bow.range`, `bow.playersOnly`, `bow.lineOfSight`, `bow.ballistic`, `bow.autoUse`, `bow.releaseMargin`)

**Movement**
- `Fly` — บินด้วย velocity: กด Space ขึ้น, กด Shift ลง, ปล่อยลอยตัว, WASD เคลื่อนที่ด้วย `fly.speed` 0.28 (เพดาน 0.5)
- `Speed` — เร่งความเร็วพื้น (`speed.perTick` 0.34, เพดาน 0.72)
- `NoFall` — ล้าง fall distance ตอนตกลงมา (`nofall.maxFall` 3.0)
- `Step` — เพิ่ม step height (`step.height` 1.0, เพดาน 1.25)
- `Jesus` — เดินบนผิวน้ำด้วยการดัน velocity ขึ้นเบา ๆ (`jesus.lift` 0.045)
- `Sprint` — sprint อัตโนมัติเมื่อเดินหน้า

**Player**
- `AutoTotem` — ใส่ Totem ใน offhand อัตโนมัติ (SWAP click ช่อง offhand) พร้อม delay/fumble แบบมนุษย์
- `AutoArmor` — ใส่ชุดเกราะที่ดีที่สุดในกระเป๋าให้แต่ละช่อง
- `FastPlace` — ลบ cooldown การวางบล็อก

**World**
- `Scaffold` — วางบล็อกใต้เท้าระหว่างเดิน/ลอย (1 บล็อก/tick, หมุนเป้าแบบ silent)

**Render**
- `Fullbright` — ตั้ง gamma สูงสุด (16) เปิด-ปิดแล้วคืนค่าเดิม

## ช่องโหว่ / กลไกที่ใช้ (ตรวจจาก bytecode 1.21.11)

1. **Armor durability ต่อ damage event** — `LivingEntity#damageEquipment` คำนวณ `i = (int) Math.max(1.0F, amount / 4.0F)` แล้วเรียก `stack.damage(i, ...)` กับทุกชิ้น armor ที่ `damageOnHurt()` → ทุกระบบ damage event อย่างน้อย 1 durability ต่อชิ้น ไม่ว่า cooldown จะต่ำแค่ไหน
2. **เซิร์ฟเวอร์ไม่ลิมิต attack packet** — `ServerPlayNetworkHandler#onPlayerInteractEntity` เช็คแค่ระยะ 3.0 บล็อกจาก bounding box (`canInteractWithEntityIn(player, box, 3.0)`) แล้วส่งเข้า `player.attack(entity)` ตรง ๆ ไม่มี per-tick cap และไม่ปฏิเสธตอน cooldown ยังไม่เต็ม (cooldown แค่คูณดาเมจ 0.2x) → ยิง `PlayerInteractEntityC2SPacket.attack` หลายครั้ง/tick ได้ = armor แตกเร็วสุดในวานิลลา (8-30 packet/tick × 20 TPS = 160-600 durability loss/วินาที ต่อชิ้น ก่อนหัก Unbreaking)
3. **ไม่มีการเช็ค line-of-sight ฝั่งเซิร์ฟเวอร์** — `canInteractWithEntityIn` เช็คแค่ระยะ → ตั้ง `aura.lineOfSight` เป็น `false` เพื่อตีทะลุกำแพง
4. **ตีเดียว armor แตกจริง ๆ** ต้องมี damage ก้อนใหญ่จากฝั่งปลั๊กอิน (เช่น AstralUp Black Flash `damage(charge×2)` ที่ยิงจาก `PlayerItemBreakEvent`) — durability ที่หักคือ `charge×2 / 4` ต่อชิ้น ต้องมี charge ≥ ~2400 ถึงจะล้าง full netherite ในหนึ่งครั้ง
5. **ดาเมจธนูวานิลลา (bytecode 1.21.11)** — `BowItem.onStoppedUsing`: speed = pullProgress × 3.0, divergence 1.0, crit flag = `pullProgress == 1.0F` (คือต้องดึง ≥ 20 tick); `PersistentProjectileEntity.onEntityHit`: `i = ceil(velocity.length() × 2.0)` แล้ว `EnchantmentHelper.getDamage` (Power V = +1.0 + 0.5×4 = +3.0) แล้วถ้า crit บวก `random.nextInt(i/2 + 2)` → ยิงเต็ม draw ด้วย Power V = 6 + 3 = 9, crit สูงสุด +5 = **14 ดาเมจดิบ** ต่อนัด; ลูกธนู Harming II = 12 ดาเมจ (ทะลุ armor) แต่ไม่บวกกับดาเมจธนู (i-frames) → วานิลลาไม่มีทางยิงธนูดอกเดียว 20→0 ได้ (เพดาน ~14) และเซิร์ฟเวอร์คำนวณดาเมจธนูเอง client แก้ไม่ได้ → ที่ทำได้สุดคือให้ทุกนัดเป็น full-draw crit + เข้าเป้าเสมอ (BowAimbot) และใช้ธนู Harming II กับเป้า armor หนา

## ไฟล์
- `src/main/java/dev/wraith/` — entrypoint, config, rotation manager, GUI, modules
- `src/main/java/dev/wraith/mixin/` — `ClientPlayerEntityMixin` (silent rotation), `ClientPlayNetworkHandlerMixin` (velocity)
- `src/main/resources/wraith.mixins.json`, `fabric.mod.json`
- `.github/workflows/build.yml` — build + release บน GitHub Actions
