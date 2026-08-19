package com.example.videosync;

import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class WatchRoomActivity extends AppCompatActivity {

    private PlayerView playerView;
    private ExoPlayer player;

    private TextView currentReaction;
    private TextView roomCode;
    private TextView selectedMovie;

    private DatabaseReference videoRef;
    private ValueEventListener videoListener;

    private DatabaseReference reactionRef;
    private ValueEventListener reactionListener;

    private DatabaseReference movieRef;
    private ValueEventListener movieListener;

    private boolean updatingFromFirebase = false;
    private boolean movieLoaded = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_watch_room);

        playerView = findViewById(R.id.playerView);
        currentReaction = findViewById(R.id.currentReaction);
        roomCode = findViewById(R.id.roomCode);
        selectedMovie = findViewById(R.id.selectedMovie);

        Button movieDragon = findViewById(R.id.movieDragon);
        Button movieDespicable = findViewById(R.id.movieDespicable);
        Button movieRatatouille = findViewById(R.id.movieRatatouille);

        Button wow = findViewById(R.id.reactionWow);
        Button laugh = findViewById(R.id.reactionLaugh);
        Button cry = findViewById(R.id.reactionCry);
        Button love = findViewById(R.id.reactionLove);

        Button backButton = findViewById(R.id.backButton);
        Button playButton = findViewById(R.id.playButton);
        Button nextButton = findViewById(R.id.nextButton);
        Button leaveRoomButton = findViewById(R.id.leaveRoomButton);

        String code = getIntent().getStringExtra("room_code");

        if (code == null || code.isEmpty()) {
            Toast.makeText(
                    this,
                    "Код комнаты не найден",
                    Toast.LENGTH_LONG
            ).show();
            finish();
            return;
        }

        roomCode.setText("Код комнаты: " + code);

        FirebaseDatabase database = FirebaseDatabase.getInstance(
                "https://videosync-e2da9-default-rtdb.europe-west1.firebasedatabase.app"
        );

        videoRef = database
                .getReference("rooms")
                .child(code)
                .child("video");

        reactionRef = database
                .getReference("rooms")
                .child(code)
                .child("reaction");

        movieRef = database
                .getReference("rooms")
                .child(code)
                .child("movie");

        player = new ExoPlayer.Builder(this).build();
        playerView.setPlayer(player);

        movieDragon.setOnClickListener(v ->
                selectMovie("How to Train Dragon 2", R.raw.how_to_train_dragon_2)
        );

        movieDespicable.setOnClickListener(v ->
                selectMovie("Despicable Me", R.raw.despicable_me)
        );

        movieRatatouille.setOnClickListener(v ->
                selectMovie("Ratatouille", R.raw.ratatouille)
        );

        wow.setOnClickListener(v -> sendReaction("😮"));
        laugh.setOnClickListener(v -> sendReaction("😂"));
        cry.setOnClickListener(v -> sendReaction("😭"));
        love.setOnClickListener(v -> sendReaction("❤️"));

        playButton.setOnClickListener(v -> {
            if (player.isPlaying()) {
                player.pause();
                if (!updatingFromFirebase) {
                    videoRef.child("playing").setValue(false);
                    videoRef.child("position").setValue(
                            player.getCurrentPosition()
                    );
                }
            } else {
                player.play();

                if (!updatingFromFirebase) {
                    videoRef.child("playing").setValue(true);
                    videoRef.child("position").setValue(
                            player.getCurrentPosition()
                    );
                }
            }
        });

        backButton.setOnClickListener(v -> {
            long newPosition = Math.max(
                    player.getCurrentPosition() - 10000,
                    0
            );

            player.seekTo(newPosition);

            if (!updatingFromFirebase) {
                videoRef.child("position").setValue(newPosition);
            }
        });

        nextButton.setOnClickListener(v -> {
            long position = player.getCurrentPosition();
            long duration = player.getDuration();

            long newPosition;

            if (duration != C.TIME_UNSET && duration >= 0) {
                newPosition = Math.min(position + 10000, duration);
            } else {
                newPosition = position + 10000;
            }

            player.seekTo(newPosition);

            if (!updatingFromFirebase) {
                videoRef.child("position").setValue(newPosition);
            }
        });

        videoListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {

                if (!snapshot.exists()) {
                    return;
                }

                Boolean playing = snapshot
                        .child("playing")
                        .getValue(Boolean.class);

                Long position = snapshot
                        .child("position")
                        .getValue(Long.class);

                updatingFromFirebase = true;

                if (position != null) {
                    player.seekTo(position);
                }

                if (playing != null) {
                    if (playing) {
                        player.play();
                    } else {
                        player.pause();
                    }
                }

                updatingFromFirebase = false;
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(
                        WatchRoomActivity.this,
                        "Ошибка синхронизации: " + error.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        };

        videoRef.addValueEventListener(videoListener);

        reactionListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                String reaction = snapshot.getValue(String.class);

                if (reaction != null) {
                    currentReaction.setText(reaction);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(
                        WatchRoomActivity.this,
                        "Ошибка реакций: " + error.getMessage(),
                        Toast.LENGTH_SHORT
                ).show();
            }
        };

        reactionRef.addValueEventListener(reactionListener);

        movieListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {

                String movie = snapshot.getValue(String.class);

                if (movie == null || movie.isEmpty()) {
                    selectedMovie.setText("Фильм ещё не выбран");
                    return;
                }

                selectedMovie.setText(movie);

                if (!movieLoaded) {
                    movieLoaded = true;
                    if (movie.equals("How to Train Dragon 2")) {
                        loadMovie(R.raw.how_to_train_dragon_2);
                    } else if (movie.equals("Despicable Me")) {
                        loadMovie(R.raw.despicable_me);
                    } else if (movie.equals("Ratatouille")) {
                        loadMovie(R.raw.ratatouille);
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(
                        WatchRoomActivity.this,
                        "Ошибка выбора фильма: " + error.getMessage(),
                        Toast.LENGTH_SHORT
                ).show();
            }
        };

        movieRef.addValueEventListener(movieListener);

        leaveRoomButton.setOnClickListener(v -> finish());
    }

    private void selectMovie(String movieName, int videoResource) {
        movieRef.setValue(movieName);
        selectedMovie.setText(movieName);
        movieLoaded = true;
        loadMovie(videoResource);
    }

    private void loadMovie(int videoResource) {
        Uri videoUri = Uri.parse(
                "android.resource://" + getPackageName() + "/" + videoResource
        );

        MediaItem mediaItem = MediaItem.fromUri(videoUri);

        player.setMediaItem(mediaItem);
        player.prepare();

        videoRef.child("playing").setValue(false);
        videoRef.child("position").setValue(0);
    }

    private void sendReaction(String reaction) {
        currentReaction.setText(reaction);

        if (reactionRef != null) {
            reactionRef.setValue(reaction);
        }
    }

    @Override
    protected void onStop() {
        super.onStop();

        if (player != null) {
            player.pause();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (videoRef != null && videoListener != null) {
            videoRef.removeEventListener(videoListener);
        }

        if (reactionRef != null && reactionListener != null) {
            reactionRef.removeEventListener(reactionListener);
        }

        if (movieRef != null && movieListener != null) {
            movieRef.removeEventListener(movieListener);
        }

        if (player != null) {
            player.release();
            player = null;
        }
    }
}