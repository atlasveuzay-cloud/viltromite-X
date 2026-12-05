"""Generates every texture + the JSON models for Viltrumite X (run from the project root)."""
import json, os
from PIL import Image, ImageDraw

A = "src/main/resources/assets/viltrumitex"
RED = (200, 30, 40, 255); DRED = (150, 20, 30, 255)
WHITE = (240, 240, 245, 255); BLUE = (30, 70, 175, 255); DBLUE = (20, 45, 125, 255)
YEL = (250, 205, 40, 255); DARK = (25, 25, 35, 255)

def fill(img, x0, y0, x1, y1, c):
    ImageDraw.Draw(img).rectangle((x0, y0, x1 - 1, y1 - 1), fill=c)

def shade(img):
    px = img.load()
    for y in range(img.height):
        for x in range(img.width):
            r, g, b, a = px[x, y]
            if a:
                k = 0.93 + 0.07 * (((x * 7 + y * 13) % 5) / 4)
                px[x, y] = (int(r * k), int(g * k), int(b * k), a)

def save(img, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)

# ---------------------------------------------------------------- armor layers (64x32)
def omni_layer1():
    i = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    fill(i, 0, 0, 32, 16, RED); fill(i, 8, 0, 16, 8, DRED); fill(i, 8, 10, 16, 12, WHITE)   # mask
    fill(i, 16, 16, 40, 32, RED); fill(i, 23, 20, 25, 28, WHITE)                              # torso + white chest line
    fill(i, 16, 28, 40, 30, BLUE)                                                             # blue belt
    fill(i, 40, 16, 56, 32, RED); fill(i, 40, 20, 56, 23, BLUE); fill(i, 44, 16, 48, 20, BLUE) # arms, blue shoulders
    fill(i, 40, 28, 56, 32, WHITE)                                                            # white gloves
    fill(i, 0, 16, 16, 32, WHITE)                                                             # white boots
    fill(i, 0, 29, 16, 32, DRED)                                                              # soles
    shade(i); return i

def omni_layer2():
    i = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    fill(i, 0, 16, 16, 32, BLUE)
    fill(i, 16, 16, 40, 32, BLUE); fill(i, 16, 20, 40, 23, WHITE)                             # white belt
    shade(i); return i

def inv_layer1():
    i = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    fill(i, 0, 0, 32, 16, BLUE); fill(i, 8, 0, 16, 8, YEL); fill(i, 8, 8, 16, 9, YEL); fill(i, 8, 10, 16, 12, YEL)  # mask, yellow visor
    fill(i, 16, 16, 40, 32, BLUE); fill(i, 23, 20, 25, 32, YEL); fill(i, 35, 20, 37, 32, YEL)  # torso, yellow stripe
    fill(i, 16, 20, 20, 32, YEL); fill(i, 28, 20, 32, 32, YEL)                                 # yellow flanks
    fill(i, 40, 16, 56, 32, BLUE); fill(i, 48, 20, 52, 29, YEL); fill(i, 40, 29, 56, 32, YEL)  # arms, stripe, gloves
    fill(i, 0, 16, 16, 32, YEL); fill(i, 0, 29, 16, 32, DBLUE)                                 # yellow boots
    shade(i); return i

def inv_layer2():
    i = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    fill(i, 0, 16, 16, 32, BLUE); fill(i, 5, 20, 7, 32, YEL); fill(i, 13, 20, 15, 32, YEL)
    fill(i, 16, 16, 40, 32, BLUE); fill(i, 16, 20, 40, 23, YEL)
    shade(i); return i

def omni_cape():
    i = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    fill(i, 0, 0, 64, 32, RED); fill(i, 22, 18, 46, 24, WHITE); fill(i, 22, 0, 46, 2, DRED)
    shade(i); return i

for name, l1, l2 in (("omni", omni_layer1(), omni_layer2()), ("invincible", inv_layer1(), inv_layer2())):
    for d in ("humanoid", "humanoid_baby"):
        save(l1, f"{A}/textures/entity/equipment/{d}/{name}.png")
    save(l2, f"{A}/textures/entity/equipment/humanoid_leggings/{name}.png")
save(omni_cape(), f"{A}/textures/entity/equipment/wings/omni_cape.png")

# ---------------------------------------------------------------- 16x16 item icons
def icon(kind, base, accent):
    i = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(i)
    if kind == "helmet":
        d.rectangle((3, 3, 12, 12), fill=base); d.rectangle((4, 7, 11, 9), fill=accent); d.rectangle((6, 10, 9, 12), fill=(0, 0, 0, 0))
    elif kind == "chestplate":
        d.rectangle((3, 2, 12, 14), fill=base); d.rectangle((0, 2, 3, 9), fill=base); d.rectangle((12, 2, 15, 9), fill=base)
        d.rectangle((6, 2, 9, 3), fill=(0, 0, 0, 0)); d.rectangle((7, 4, 8, 12), fill=accent); d.rectangle((0, 8, 3, 9), fill=accent); d.rectangle((12, 8, 15, 9), fill=accent)
    elif kind == "leggings":
        d.rectangle((3, 2, 12, 5), fill=accent); d.rectangle((3, 6, 7, 14), fill=base); d.rectangle((8, 6, 12, 14), fill=base)
    else:
        d.rectangle((2, 7, 6, 13), fill=accent); d.rectangle((9, 7, 13, 13), fill=accent); d.rectangle((2, 12, 6, 13), fill=base); d.rectangle((9, 12, 13, 13), fill=base)
    px = i.load(); out = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); op = out.load()
    for y in range(16):
        for x in range(16):
            if px[x, y][3]:
                op[x, y] = px[x, y]
            else:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < 16 and 0 <= ny < 16 and px[nx, ny][3]:
                        op[x, y] = DARK; break
    return out

for kind in ("helmet", "chestplate", "leggings", "boots"):
    save(icon(kind, RED, WHITE) if kind != "leggings" else icon(kind, BLUE, WHITE), f"{A}/textures/item/omni_{kind}.png")
    save(icon(kind, BLUE, YEL) if kind != "boots" else icon(kind, BLUE, YEL), f"{A}/textures/item/invincible_{kind}.png")

# ---------------------------------------------------------------- json
def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)

for name in ("omni", "invincible"):
    for kind in ("helmet", "chestplate", "leggings", "boots"):
        item = f"{name}_{kind}"
        w(f"{A}/items/{item}.json", {"model": {"type": "minecraft:model", "model": f"viltrumitex:item/{item}"}})
        w(f"{A}/models/item/{item}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"viltrumitex:item/{item}"}})

layers = lambda n: {"humanoid": [{"texture": f"viltrumitex:{n}"}], "humanoid_baby": [{"texture": f"viltrumitex:{n}"}], "humanoid_leggings": [{"texture": f"viltrumitex:{n}"}]}
omni = layers("omni"); omni["wings"] = [{"texture": "viltrumitex:omni_cape"}]
w(f"{A}/equipment/omni.json", {"layers": omni})
w(f"{A}/equipment/invincible.json", {"layers": layers("invincible")})

en = {
 "item.viltrumitex.omni_helmet": "Viltrumite Mask (Omni)", "item.viltrumitex.omni_chestplate": "Viltrumite Suit with Cape (Omni)",
 "item.viltrumitex.omni_leggings": "Viltrumite Pants (Omni)", "item.viltrumitex.omni_boots": "Viltrumite Boots (Omni)",
 "item.viltrumitex.invincible_helmet": "Hero Mask (Invincible)", "item.viltrumitex.invincible_chestplate": "Hero Suit (Invincible)",
 "item.viltrumitex.invincible_leggings": "Hero Pants (Invincible)", "item.viltrumitex.invincible_boots": "Hero Boots (Invincible)",
 "key.category.viltrumitex.main": "Viltrumite X",
 "key.viltrumitex.toggle": "Toggle powers", "key.viltrumitex.flight": "Super flight", "key.viltrumitex.punch": "Super punch",
 "key.viltrumitex.slam": "Ground slam", "key.viltrumitex.speed": "Super speed", "key.viltrumitex.costume": "Costume menu",
 "screen.viltrumitex.costume": "Choose your costume",
 "costume.viltrumitex.omni": "Omni-Man (red, white & blue + cape)", "costume.viltrumitex.invincible": "Invincible (yellow & blue)",
 "costume.viltrumitex.none": "Remove costume",
 "msg.viltrumitex.powers_on": "Powers ON", "msg.viltrumitex.powers_disabled": "Powers OFF", "msg.viltrumitex.powers_off": "Powers are off - press G first",
 "msg.viltrumitex.flight_on": "Super flight ON", "msg.viltrumitex.flight_off": "Super flight OFF",
 "msg.viltrumitex.speed_on": "Super speed ON", "msg.viltrumitex.speed_off": "Super speed OFF",
 "msg.viltrumitex.costume_equipped": "Costume equipped", "msg.viltrumitex.costume_removed": "Costume removed",
}
tr = {
 "item.viltrumitex.omni_helmet": "Viltrumite Maskesi (Omni)", "item.viltrumitex.omni_chestplate": "Viltrumite Kıyafeti + Pelerin (Omni)",
 "item.viltrumitex.omni_leggings": "Viltrumite Pantolonu (Omni)", "item.viltrumitex.omni_boots": "Viltrumite Botları (Omni)",
 "item.viltrumitex.invincible_helmet": "Kahraman Maskesi (Invincible)", "item.viltrumitex.invincible_chestplate": "Kahraman Kıyafeti (Invincible)",
 "item.viltrumitex.invincible_leggings": "Kahraman Pantolonu (Invincible)", "item.viltrumitex.invincible_boots": "Kahraman Botları (Invincible)",
 "key.category.viltrumitex.main": "Viltrumite X",
 "key.viltrumitex.toggle": "Güçleri aç/kapat", "key.viltrumitex.flight": "Süper uçuş", "key.viltrumitex.punch": "Süper yumruk",
 "key.viltrumitex.slam": "Yer çakma", "key.viltrumitex.speed": "Süper hız", "key.viltrumitex.costume": "Kostüm menüsü",
 "screen.viltrumitex.costume": "Kostümünü seç",
 "costume.viltrumitex.omni": "Omni-Man (kırmızı, beyaz, mavi + pelerin)", "costume.viltrumitex.invincible": "Invincible (sarı ve mavi)",
 "costume.viltrumitex.none": "Kostümü çıkar",
 "msg.viltrumitex.powers_on": "Güçler AÇIK", "msg.viltrumitex.powers_disabled": "Güçler KAPALI", "msg.viltrumitex.powers_off": "Güçler kapalı - önce G'ye bas",
 "msg.viltrumitex.flight_on": "Süper uçuş AÇIK", "msg.viltrumitex.flight_off": "Süper uçuş KAPALI",
 "msg.viltrumitex.speed_on": "Süper hız AÇIK", "msg.viltrumitex.speed_off": "Süper hız KAPALI",
 "msg.viltrumitex.costume_equipped": "Kostüm giyildi", "msg.viltrumitex.costume_removed": "Kostüm çıkarıldı",
}
w(f"{A}/lang/en_us.json", en); w(f"{A}/lang/tr_tr.json", tr)
print("assets ok")
