package com.example.cineseat;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.cineseat.model.MockData;
import com.example.cineseat.ui.SeatMapView;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        SeatMapView seatMap = findViewById(R.id.seat_map);
        seatMap.setHall(MockData.build());
    }
}
