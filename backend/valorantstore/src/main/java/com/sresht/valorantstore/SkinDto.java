package com.sresht.valorantstore;

public class SkinDto {
            String name;
            String weapon;
            String icon;
            String rarity;
            Integer price;


    public SkinDto(String name, String weapon, String icon, String rarity, Integer price) {
        this.name = name;
        this.weapon = weapon;
        this.icon = icon;
        this.rarity = rarity;
        this.price = price;
    }

    public String getName() { return name; }
    public String getWeapon() { return weapon; }
    public String getIcon() { return icon; }
    public String getRarity() { return rarity; }
}
