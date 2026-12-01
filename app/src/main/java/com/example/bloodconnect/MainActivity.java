package com.example.bloodconnect;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.bloodconnect.activities.CentreLoginActivity;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        Intent intent = new Intent(
                MainActivity.this,
                CentreLoginActivity.class
        );

        startActivity(intent);

        finish();
    }
}