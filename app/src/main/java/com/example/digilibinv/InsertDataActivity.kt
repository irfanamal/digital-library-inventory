package com.example.digilibinv

import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.firestore.FirebaseFirestore

class InsertDataActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_insert_data)

        db = FirebaseFirestore.getInstance()

        val etTitle = findViewById<TextInputEditText>(R.id.etTitle)
        val etAuthor = findViewById<TextInputEditText>(R.id.etAuthor)
        val etYear = findViewById<TextInputEditText>(R.id.etYear)
        val btnSave = findViewById<Button>(R.id.btnSave)

        btnSave.setOnClickListener {
            val title = etTitle.text.toString()
            val author = etAuthor.text.toString()
            val yearStr = etYear.text.toString()

            if (title.isNotEmpty() && author.isNotEmpty() && yearStr.isNotEmpty()) {
                val year = yearStr.toInt()
                val book = Book(title, author, year)
                saveBookToFirestore(book)
            } else {
                Toast.makeText(this, getString(R.string.empty_fields), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun saveBookToFirestore(book: Book) {
        db.collection("books")
            .add(book)
            .addOnSuccessListener {
                Toast.makeText(this, getString(R.string.save_success), Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener {
                Toast.makeText(this, getString(R.string.save_failure), Toast.LENGTH_SHORT).show()
            }
    }
}
