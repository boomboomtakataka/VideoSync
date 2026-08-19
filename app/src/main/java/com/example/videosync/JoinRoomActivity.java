package com.example.videosync;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class JoinRoomActivity extends AppCompatActivity {

    private EditText codeInput;
    private Button joinButton;

    private DatabaseReference roomsRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_join_room);

        codeInput = findViewById(R.id.codeInput);
        joinButton = findViewById(R.id.joinButton);

        roomsRef = FirebaseDatabase.getInstance()
                .getInstance("https://videosync-e2da9-default-rtdb.europe-west1.firebasedatabase.app")
                .getReference("rooms");

        joinButton.setOnClickListener(v -> {

            String code = codeInput.getText().toString().trim();

            if (code.isEmpty()) {
                codeInput.setError("Введите код комнаты");
                return;
            }

            checkRoom(code);
        });
    }

    private void checkRoom(String code) {

        Toast.makeText(
                this,
                "Проверяю комнату: " + code,
                Toast.LENGTH_SHORT
        ).show();

        roomsRef.child(code).addListenerForSingleValueEvent(
                new ValueEventListener() {

                    @Override
                    public void onDataChange(DataSnapshot snapshot) {

                        if (snapshot.exists()) {

                            Toast.makeText(
                                    JoinRoomActivity.this,
                                    "Комната найдена!",
                                    Toast.LENGTH_SHORT
                            ).show();

                            Intent intent = new Intent(
                                    JoinRoomActivity.this,
                                    WatchRoomActivity.class
                            );

                            intent.putExtra("room_code", code);

                            startActivity(intent);

                        } else {

                            Toast.makeText(
                                    JoinRoomActivity.this,
                                    "Комната НЕ найдена: " + code,
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }

                    @Override
                    public void onCancelled(DatabaseError error) {

                        Toast.makeText(
                                JoinRoomActivity.this,
                                "Firebase ошибка: " + error.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                }
        );
    }
}