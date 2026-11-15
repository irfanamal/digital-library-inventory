package com.example.digilibinv

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val btnAddNewItem = findViewById<Button>(R.id.btnAddNewItem)
        btnAddNewItem.setOnClickListener {
            val intent = Intent(this, InsertDataActivity::class.java)
            startActivity(intent)
        }

        val btnSearchBook = findViewById<Button>(R.id.btnSearchBook)
        btnSearchBook.setOnClickListener {
            val intent = Intent(this, SearchBookActivity::class.java)
            startActivity(intent)
        }

        val btnPrintQr = findViewById<Button>(R.id.btnPrintQr)
        btnPrintQr.setOnClickListener {
            val intent = Intent(this, PrintQrActivity::class.java)
            startActivity(intent)
        }

        val btnUpdateItem = findViewById<Button>(R.id.btnUpdateItem)
        btnUpdateItem.setOnClickListener {
            val intent = Intent(this, UpdateBookActivity::class.java)
            startActivity(intent)
        }

        val btnDeleteItem = findViewById<Button>(R.id.btnDeleteItem)
        btnDeleteItem.setOnClickListener {
            val intent = Intent(this, DeleteBookActivity::class.java)
            startActivity(intent)
        }
    }
}
