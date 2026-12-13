package com.example.superultima;

import android.content.Intent;
import android.graphics.Matrix;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.example.superultima.cardgame.CardActivity;
import com.example.superultima.decksdata.DeckInfo;
import com.example.superultima.decksdata.DecksRepository;
import com.google.android.material.card.MaterialCardView;
import java.util.ArrayList;
import java.util.List;

/**
 * The main menu activity for the Super Ultima application.
 * Provides options to start a new game, browse card decks, or read the game rules.
 */
public class MainActivity extends AppCompatActivity {
    private DeckInfo selectedDeck;
    private View selectedDeckView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // The small decks.
        GridLayout decksContainer = findViewById(R.id.decksContainer);
        List<DeckInfo> decks = DecksRepository.getDecks();

        for (DeckInfo deck : decks) {
            MaterialCardView card = (MaterialCardView) LayoutInflater.from(this)
                    .inflate(R.layout.decks, decksContainer, false);

            ImageView image = card.findViewById(R.id.deckImage);
            image.setImageResource(deck.image);
            image.setAlpha(deck.locked ? 0.35f : 1f);
            card.findViewById(R.id.deckLock)
                    .setVisibility(deck.locked ? View.VISIBLE : View.GONE);
            card.setContentDescription(deck.name);

            // Each column gets the same width.
            GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                    GridLayout.spec(GridLayout.UNDEFINED),
                    GridLayout.spec(GridLayout.UNDEFINED, 1f));
            params.width = 0;
            params.height = dp(88);
            params.setMargins(dp(4), dp(4), dp(4), dp(4));
            card.setLayoutParams(params);

            card.setOnClickListener(v -> selectDeck(deck, card));
            decksContainer.addView(card);

            if (selectedDeck == null) {
                selectDeck(deck, card); // the first deck at start
            }
        }

        // Fit the big picture again if the size of its frame changes.
        findViewById(R.id.bigDeckImage).addOnLayoutChangeListener(
                (v, l, t, r, b, oldL, oldT, oldR, oldB) ->
                        fillFrame((ImageView) v, selectedDeck.focusY));

        // Keep the screen clear of the system bars.
        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main),
                (v, insets) -> {
                    Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                    v.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom
                    );
                    return insets;
                }
        );

        // PLAY NOW: opens the game setup with the chosen deck.
        Button playButton = findViewById(R.id.playButton);
        playButton.setOnClickListener(v -> {
            if (selectedDeck.locked) {
                Toast.makeText(this, "Buying decks is coming soon",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            Intent intent = new Intent(MainActivity.this, GameSetupActivity.class);
            intent.putExtra("deck_name", selectedDeck.name);
            startActivity(intent);
        });

        // BROWSE ALL CARDS: shows the cards of the chosen deck.
        Button browseCardsButton = findViewById(R.id.browseCardsButton);
        browseCardsButton.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, CardActivity.class);
            intent.putExtra("deck", new ArrayList<>(selectedDeck.cards));
            startActivity(intent);
        });

        // RULES: explains how to play.
        Button rulesButton = findViewById(R.id.rulesButton);
        rulesButton.setOnClickListener(v -> {
            new AlertDialog.Builder(MainActivity.this)
                    .setTitle("SUPER ULTIMA - RULES")
                    .setMessage(
                            "OBJECTIVE\n\n" +
                                    "The objective is to win more quartets.\n\n" +

                                    "SETUP\n\n" +
                                    "• The cards are dealt among the players.\n" +
                                    "• Each player places their cards face down in a pile, one card on top of another.\n" +
                                    "• Players only look at the top card of their pile.\n\n" +

                                    "HOW TO PLAY\n\n" +
                                    "1. The player immediately after the dealer starts the round.\n" +
                                    "2. The starting player looks at the characteristics of their top card.\n" +
                                    "3. They choose one characteristic that they believe has the best value compared with the other players' cards.\n" +
                                    "4. All players reveal their top card and compare the chosen characteristic.\n" +
                                    "5. The player with the best value wins all the cards in the round.\n" +
                                    "6. The winner places the cards they won at the bottom of their pile.\n" +
                                    "7. The winner then chooses the characteristic for the next round.\n\n" +

                                    "SUPERULTIMA\n\n" +
                                    "• The SuperUltima wins against all other cards.\n" +
                                    "• However, when the cards are A1, B1, C1, etc., the SuperUltima does not automatically win. The chosen characteristic must be compared normally.\n\n" +

                                    "TIES\n\n" +
                                    "• If two or more cards have the same value for the chosen characteristic, all the cards remain in the center.\n" +
                                    "• The next round is played normally.\n" +
                                    "• The winner of the next round wins all the cards that have accumulated in the center.\n\n" +

                                    "WINNING THE GAME\n\n" +
                                    "The game continues until a player has collected the most quartets.\n\n" +
                                    "That player is the winner."
                    )
                    .setPositiveButton("OK", null)
                    .show();
        });
    }

    /** Shows the tapped deck in the big card. */
    private void selectDeck(DeckInfo deck, MaterialCardView card) {
        if (selectedDeckView != null) {
            ((MaterialCardView) selectedDeckView).setStrokeWidth(0);
        }
        selectedDeck = deck;
        selectedDeckView = card;
        card.setStrokeWidth(dp(3));

        ImageView image = findViewById(R.id.bigDeckImage);
        image.setImageResource(deck.image);
        image.setAlpha(deck.locked ? 0.45f : 1f);
        image.post(() -> fillFrame(image, selectedDeck.focusY));

        TextView name = findViewById(R.id.bigDeckName);
        name.setText(deck.name);

        TextView info = findViewById(R.id.bigDeckInfo);
        info.setText((deck.locked ? "Locked deck · " : "") + deck.cards.size() + " cards");

        Button play = findViewById(R.id.playButton);
        play.setText(deck.locked ? "UNLOCK" : "PLAY NOW");
        findViewById(R.id.browseCardsButton).setEnabled(!deck.locked);
    }

    /** Fills the frame with no bars, keeping the chosen part of the picture. */
    private void fillFrame(ImageView view, float focusY) {
        Drawable picture = view.getDrawable();
        if (picture == null) return;

        float width = picture.getIntrinsicWidth();
        float height = picture.getIntrinsicHeight();
        float scale = Math.max(view.getWidth() / width, view.getHeight() / height);

        Matrix matrix = new Matrix();
        matrix.setScale(scale, scale);
        matrix.postTranslate(
                (view.getWidth() - width * scale) / 2f,
                (view.getHeight() - height * scale) * focusY);
        view.setImageMatrix(matrix);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}