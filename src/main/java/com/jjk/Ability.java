package com.jjk;

public enum Ability {
    // Сукуна
    DISMANTLE("Рассечение", 15, 20),
    CLEAVE("Разрез", 30, 60),
    FUGA("Открытие: Огненная стрела", 60, 200),
    SHRINE("Расширение: Злобное святилище", 100, 1800),
    // Годжо
    BLUE("Синий", 20, 100),
    RED("Красный", 30, 80),
    PURPLE("Пурпурный", 70, 300),
    INFINITY("Бесконечность", 10, 20),
    VOID("Расширение: Безграничная пустота", 100, 1800),
    // Мегуми
    DOGS("Божественные псы", 40, 400),
    NUE("Нуэ", 25, 120),
    SHADOW("Теневые путы", 20, 100),
    SHADOW_STEP("Теневой шаг", 15, 60),
    // Инумаки
    STOP("Замри!", 25, 100),
    EXPLODE("Взорвись!", 30, 100),
    GETLOST("Прочь!", 20, 80),
    // Тодо
    BOOGIE("Буги-вуги", 15, 40),
    BLACKFLASH("Чёрная вспышка", 35, 100),
    // Нанами
    RATIO("Соотношение 7:3", 20, 60),
    OVERTIME("Сверхурочная работа", 40, 400),
    // Юта
    RIKA("Рика", 60, 600),
    KATANA("Катана ПЭ", 30, 100),
    MIMIC("Мимикрия", 40, 200),
    // Юки
    MASS_SLAM("Удар массы", 30, 120),
    METEOR("Звёздная ярость", 70, 400),
    GARUDA("Пике Гаруды", 25, 100);

    public final String title;
    public final float cost;      // стоимость в проклятой энергии
    public final int cooldown;    // перезарядка в тиках (20 тиков = 1 сек)

    Ability(String title, float cost, int cooldown) {
        this.title = title;
        this.cost = cost;
        this.cooldown = cooldown;
    }

    public String iconName() {
        return name().toLowerCase();
    }
}
