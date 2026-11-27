package com.g12k.papai;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The word bank of the English and Spanish bonus: rules only, no Android classes. Every entry has an id, the id of its
 * picture (drawn by WordArt), and the word in Portuguese, English and Spanish, all upper case with only font characters.
 */
final class Words {
    static final int ANIMAL = 0, FOOD = 1, COLOR = 2, NUMBER = 3, BODY = 4, THING = 5, FAMILY = 6, PHRASE = 7;

    static final class Word {
        final String id, pic, pt, en, es;
        final int cat;

        Word(int cat, String id, String pic, String pt, String en, String es) {
            this.cat = cat;
            this.id = id;
            this.pic = pic;
            this.pt = pt;
            this.en = en;
            this.es = es;
        }

        /** The word in "pt", "en" or "es". */
        String in(String lang) {
            return "en".equals(lang) ? en : "es".equals(lang) ? es : pt;
        }
    }

    private static final List<Word> ALL = new ArrayList<>();

    private static void add(int cat, String id, String pic, String pt, String en, String es) {
        ALL.add(new Word(cat, id, pic, pt, en, es));
    }

    static {
        add(ANIMAL, "dog", "dog", "CACHORRO", "DOG", "PERRO");
        add(ANIMAL, "cat", "cat", "GATO", "CAT", "GATO");
        add(ANIMAL, "bird", "bird", "PÁSSARO", "BIRD", "PÁJARO");
        add(ANIMAL, "fish", "fish", "PEIXE", "FISH", "PEZ");
        add(ANIMAL, "cow", "cow", "VACA", "COW", "VACA");
        add(ANIMAL, "horse", "horse", "CAVALO", "HORSE", "CABALLO");
        add(ANIMAL, "duck", "duck", "PATO", "DUCK", "PATO");
        add(ANIMAL, "pig", "pig", "PORCO", "PIG", "CERDO");

        add(FOOD, "apple", "apple", "MAÇÃ", "APPLE", "MANZANA");
        add(FOOD, "banana", "banana", "BANANA", "BANANA", "PLÁTANO");
        add(FOOD, "orange", "orange", "LARANJA", "ORANGE", "NARANJA");
        add(FOOD, "strawberry", "strawberry", "MORANGO", "STRAWBERRY", "FRESA");
        add(FOOD, "milk", "milk", "LEITE", "MILK", "LECHE");
        add(FOOD, "bread", "bread", "PÃO", "BREAD", "PAN");
        add(FOOD, "water", "water", "ÁGUA", "WATER", "AGUA");

        add(COLOR, "red", "c_red", "VERMELHO", "RED", "ROJO");
        add(COLOR, "blue", "c_blue", "AZUL", "BLUE", "AZUL");
        add(COLOR, "yellow", "c_yellow", "AMARELO", "YELLOW", "AMARILLO");
        add(COLOR, "green", "c_green", "VERDE", "GREEN", "VERDE");
        add(COLOR, "c_orange", "c_orange", "LARANJA", "ORANGE", "NARANJA");
        add(COLOR, "purple", "c_purple", "ROXO", "PURPLE", "MORADO");
        add(COLOR, "pink", "c_pink", "ROSA", "PINK", "ROSA");
        add(COLOR, "black", "c_black", "PRETO", "BLACK", "NEGRO");
        add(COLOR, "white", "c_white", "BRANCO", "WHITE", "BLANCO");

        add(NUMBER, "n1", "n1", "UM", "ONE", "UNO");
        add(NUMBER, "n2", "n2", "DOIS", "TWO", "DOS");
        add(NUMBER, "n3", "n3", "TRÊS", "THREE", "TRES");
        add(NUMBER, "n4", "n4", "QUATRO", "FOUR", "CUATRO");
        add(NUMBER, "n5", "n5", "CINCO", "FIVE", "CINCO");

        add(BODY, "hand", "hand", "MÃO", "HAND", "MANO");
        add(BODY, "foot", "foot", "PÉ", "FOOT", "PIE");
        add(BODY, "nose", "nose", "NARIZ", "NOSE", "NARIZ");
        add(BODY, "eyes", "eyes", "OLHOS", "EYES", "OJOS");
        add(BODY, "mouth", "mouth", "BOCA", "MOUTH", "BOCA");
        add(BODY, "ear", "ear", "ORELHA", "EAR", "OREJA");

        add(THING, "car", "car", "CARRO", "CAR", "COCHE");
        add(THING, "ball", "ball", "BOLA", "BALL", "PELOTA");
        add(THING, "house", "house", "CASA", "HOUSE", "CASA");
        add(THING, "sun", "sun", "SOL", "SUN", "SOL");
        add(THING, "moon", "moon", "LUA", "MOON", "LUNA");
        add(THING, "tree", "tree", "ÁRVORE", "TREE", "ÁRBOL");
        add(THING, "book", "book", "LIVRO", "BOOK", "LIBRO");
        add(THING, "shoe", "shoe", "SAPATO", "SHOE", "ZAPATO");

        add(FAMILY, "mom", "mom", "MAMÃE", "MOM", "MAMÁ");
        add(FAMILY, "dad", "dad", "PAPAI", "DAD", "PAPÁ");
        add(FAMILY, "grandma", "grandma", "VOVÓ", "GRANDMA", "ABUELA");
        add(FAMILY, "grandpa", "grandpa", "VOVÔ", "GRANDPA", "ABUELO");
        add(FAMILY, "brother", "brother", "IRMÃO", "BROTHER", "HERMANO");

        add(PHRASE, "good_morning", "s_morning", "BOM DIA", "GOOD MORNING", "BUENOS DÍAS");
        add(PHRASE, "good_night", "s_night", "BOA NOITE", "GOOD NIGHT", "BUENAS NOCHES");
        add(PHRASE, "hello", "s_hello", "OI", "HELLO", "HOLA");
        add(PHRASE, "thank_you", "s_thanks", "OBRIGADO", "THANK YOU", "GRACIAS");
        add(PHRASE, "i_love_you", "s_love", "EU TE AMO", "I LOVE YOU", "TE QUIERO");
        add(PHRASE, "bye_bye", "s_bye", "TCHAU", "BYE BYE", "ADIÓS");
        add(PHRASE, "please", "s_please", "POR FAVOR", "PLEASE", "POR FAVOR");
    }

    private Words() {
    }

    static List<Word> all() {
        return Collections.unmodifiableList(ALL);
    }

    static List<Word> of(int... cats) {
        List<Word> out = new ArrayList<>();
        for (Word w : ALL) for (int c : cats) if (w.cat == c) out.add(w);
        return out;
    }

    /** Things a child can find in a picture: animals, food, body, things and family. */
    static List<Word> nouns() {
        return of(ANIMAL, FOOD, BODY, THING, FAMILY);
    }

    static List<Word> colors() {
        return of(COLOR);
    }

    static List<Word> numbers() {
        return of(NUMBER);
    }

    static List<Word> phrases() {
        return of(PHRASE);
    }

    /** The count (1 to 5) of a number word. */
    static int numberOf(Word w) {
        return w.pic.charAt(1) - '0';
    }

    /** Every picture id that WordArt must be able to draw. */
    static List<String> pictureIds() {
        Set<String> ids = new LinkedHashSet<>();
        for (Word w : ALL) ids.add(w.pic);
        return new ArrayList<>(ids);
    }
}
