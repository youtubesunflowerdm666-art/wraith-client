# Wraith (Minecraft 1.21.11 / Fabric client mod)

ชุด cheat ฝั่ง client สำหรับ Minecraft 1.21.11 — มี KillAura แบบ silent aim, movement assists, auto totem/armor, scaffold, fullbright และ panel เปิด/ปิดโมดูล

## ต้องมีอะไรบ้าง
- Minecraft **1.21.11**
- Fabric Loader **0.20.1** ขึ้นไป
- Fabric API **0.141.6+1.21.11**
- วาง `wraith-1.1.0.jar` ไว้ในโฟลเดอร์ `mods/`

## วิธี build
build ผ่าน GitHub Actions เท่านั้น (`.github/workflows/build.yml`):
- push ขึ้น `main` → build + artifact `wraith-jar`
- `Actions → build → Run workflow` → build + GitHub Release `v1.1.0-buildN` พร้อมไฟล์ `wraith-1.1.0.jar`

## ปุ่มลัด
| ปุ่ม | ฟังก์ชัน |
|---|---|
| `Right Shift` | เปิด/ปิด panel ของ Wraith |
| LMB ใน panel | เปิด/ปิดโมดูล |
| RMB ใน panel | ตั้งปุ่ม toggle ให้โมดูล (ESC = ล้าง) |
| ESC | ปิด panel |

HUD มุมขวาบนจะโชว์รายการโมดูลที่เปิดอยู่ รายการโมดูล + ปุ่ม + ค่า config เก็บใน `.minecraft/config/wraith.json`

## โมดูล

**Combat**
- `KillAura` — ตีเป้าที่ใกล้ที่สุดในระยะ (ค่าเริ่มต้น 3.2 บล็อก) หมุนเป้าแบบ silent ผ่าน packet แล้วสวิงตาม CPS สุ่ม 8–13
- `TriggerBot` — ตี entity ที่เล็งอยู่ หลัง reaction delay 3 tick + สุ่ม 0–1 tick, รอ attack cooldown ≥ 92%, จำกัด CPS 12
- `Velocity` — ลด/ลบ knockback จาก packet (`velocity.horizontal` / `velocity.vertical` = 0)
- `Reach` — เพิ่ม entity interaction range (`reach.blocks` ค่าเริ่มต้น 3.6, เพดาน 4.5)
- `ArmorBreaker` — ยิง attack packet ใส่เป้าใกล้สุด `breaker.packetsPerTick` ครั้ง/tick (ค่าเริ่มต้น 8, เพดาน 30) ในระยะ 3 บล็อก → ทุก packet เป็น damage event แยก → armor ทุกชิ้นเสีย durability อย่างน้อย 1 ต่อ packet (ก่อนทอย Unbreaking)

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

## ไฟล์
- `src/main/java/dev/wraith/` — entrypoint, config, rotation manager, GUI, modules
- `src/main/java/dev/wraith/mixin/` — `ClientPlayerEntityMixin` (silent rotation), `ClientPlayNetworkHandlerMixin` (velocity)
- `src/main/resources/wraith.mixins.json`, `fabric.mod.json`
- `.github/workflows/build.yml` — build + release บน GitHub Actions
