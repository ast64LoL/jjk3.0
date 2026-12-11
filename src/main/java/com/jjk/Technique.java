package com.jjk;

public enum Technique {
    SUKUNA("sukuna", "Сукуна — Святилище злобы", 0xFFE04848,
        Ability.DISMANTLE, Ability.CLEAVE, Ability.FUGA, Ability.SHRINE),
    GOJO("gojo", "Годжо — Безграничность", 0xFF55B8FF,
        Ability.BLUE, Ability.RED, Ability.PURPLE, Ability.INFINITY, Ability.VOID),
    MEGUMI("megumi", "Мегуми — Десять теней", 0xFF5C6CD8,
        Ability.DOGS, Ability.NUE, Ability.SHADOW, Ability.SHADOW_STEP),
    INUMAKI("inumaki", "Инумаки — Проклятая речь", 0xFF4CC9A8,
        Ability.STOP, Ability.EXPLODE, Ability.GETLOST),
    TODO("todo", "Тодо — Буги-вуги", 0xFFE6A23C,
        Ability.BOOGIE, Ability.BLACKFLASH),
    NANAMI("nanami", "Нанами — Соотношение 7:3", 0xFFD9C25A,
        Ability.RATIO, Ability.OVERTIME),
    YUTA("yuta", "Юта — Копирование и Рика", 0xFFE8EAF6,
        Ability.RIKA, Ability.KATANA, Ability.MIMIC),
    YUKI("yuki", "Юки — Масса звезды", 0xFFFFC857,
        Ability.MASS_SLAM, Ability.METEOR, Ability.GARUDA);

    public final String id;
    public final String title;
    public final int color;
    public final Ability[] abilities;

    Technique(String id, String title, int color, Ability... abilities) {
        this.id = id;
        this.title = title;
        this.color = color;
        this.abilities = abilities;
    }

    public static Technique byId(String id) {
        for (Technique t : values()) {
            if (t.id.equals(id)) return t;
        }
        return null;
    }
}
