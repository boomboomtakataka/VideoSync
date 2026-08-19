package com.example.videosync;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class CreateRoomActivity extends AppCompatActivity {

    TextView roomCode;
    Button startButton;

    private FirebaseDatabase database;
    private DatabaseReference roomsRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_room);

        roomCode = findViewById(R.id.roomCode);
        startButton = findViewById(R.id.startButton);

        database = FirebaseDatabase.getInstance(
                "https://videosync-e2da9-default-rtdb.europe-west1.firebasedatabase.app"
        );

        roomsRef = database.getReference("rooms");

        startButton.setOnClickListener(v -> createRoom());
    }

    private void createRoom() {

        String code = String.valueOf(
                (int) (10000 + Math.random() * 90000)
        );

        roomCode.setText("Код комнаты: " + code);

        roomsRef.child(code).child("created").setValue(true)
                .addOnSuccessListener(unused -> {

                    Toast.makeText(
                            CreateRoomActivity.this,
                            "Комната создана!",
                            Toast.LENGTH_SHORT
                    ).show();

                    Intent intent = new Intent(
                            CreateRoomActivity.this,
                            WatchRoomActivity.class
                    );

                    intent.putExtra("room_code", code);

                    startActivity(intent);
                })
                .addOnFailureListener(e -> {

                    Toast.makeText(
                            CreateRoomActivity.this,
                            "Ошибка создания комнаты: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }
}