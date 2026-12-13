package com.example.superultima.decksdata;

import com.example.superultima.cardgame.CardInfo;

import java.util.List;

public class DeckInfo {                    // the class starts here

    // Fields: the "boxes" of every deck
    public String name;
    public int image;
    public List<CardInfo> cards;

    public boolean locked = false;         // new
    public float focusY = 0.5f;            // new

    // Constructor: fills the boxes when a deck is created
    public DeckInfo(String name, int image, List<CardInfo> cards) {
        this.name = name;
        this.image = image;
        this.cards = cards;
    }
}                                          // the class ends here