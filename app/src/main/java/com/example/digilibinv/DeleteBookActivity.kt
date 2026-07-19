package com.example.digilibinv

import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.firestore.FirebaseFirestore

class DeleteBookActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private var currentBookUuid: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_delete_book)

        db = FirebaseFirestore.getInstance()

        val etSearchUuid = findViewById<TextInputEditText>(R.id.etSearchUuid)
        val btnSearch = findViewById<Button>(R.id.btnSearch)

        val etTitle = findViewById<TextInputEditText>(R.id.etTitle)
        val etAuthor = findViewById<TextInputEditText>(R.id.etAuthor)
        val etYear = findViewById<TextInputEditText>(R.id.etYear)
        val etPublisher = findViewById<TextInputEditText>(R.id.etPublisher)
        val etCondition = findViewById<TextInputEditText>(R.id.etCondition)
        val etAvailability = findViewById<TextInputEditText>(R.id.etAvailability)
        val etCategories = findViewById<TextInputEditText>(R.id.etCategories)
        val etLocation = findViewById<TextInputEditText>(R.id.etLocation)
        val btnDelete = findViewById<Button>(R.id.btnDelete)

        btnSearch.setOnClickListener {
            val uuidToSearch = etSearchUuid.text.toString().trim()
            if (uuidToSearch.isNotEmpty()) {
                fetchBookDetails(uuidToSearch, etTitle, etAuthor, etYear, etPublisher, etCondition, etAvailability, etCategories, etLocation)
            }
        }

        btnDelete.setOnClickListener {
            val uuid = currentBookUuid
            if (uuid == null) {
                Toast.makeText(this, getString(R.string.fetch_first), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            showDeleteConfirmationDialog(uuid)
        }
    }

    private fun fetchBookDetails(
        uuid: String,
        etTitle: TextInputEditText,
        etAuthor: TextInputEditText,
        etYear: TextInputEditText,
        etPublisher: TextInputEditText,
        etCondition: TextInputEditText,
        etAvailability: TextInputEditText,
        etCategories: TextInputEditText,
        etLocation: TextInputEditText
    ) {
        db.collection("books")
            .document(uuid)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val book = document.toObject(Book::class.java)
                    book?.let {
                        currentBookUuid = it.uuid
                        etTitle.setText(it.title)
                        etAuthor.setText(it.author ?: "")
                        etYear.setText(it.year?.toString() ?: "")
                        etPublisher.setText(it.publisher ?: "")
                        etCondition.setText(it.condition)
                        etAvailability.setText(it.availability)
                        etCategories.setText(it.categories?.joinToString(", ") ?: "")
                        etLocation.setText(it.physicalLocation ?: "")
                        
                        Toast.makeText(this, "Book found!", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    currentBookUuid = null
                    Toast.makeText(this, getString(R.string.uuid_not_found), Toast.LENGTH_SHORT).show()
                    clearFields(etTitle, etAuthor, etYear, etPublisher, etCondition, etAvailability, etCategories, etLocation)
                }
            }
            .addOnFailureListener {
                currentBookUuid = null
                Toast.makeText(this, getString(R.string.search_error), Toast.LENGTH_SHORT).show()
            }
    }

    private fun clearFields(vararg fields: TextInputEditText) {
        for (field in fields) {
            field.setText("")
        }
    }

    private fun showDeleteConfirmationDialog(uuid: String) {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.delete_confirm_title))
            .setMessage(getString(R.string.delete_confirm_msg))
            .setPositiveButton(getString(R.string.btn_delete)) { _, _ ->
                deleteBookFromFirestore(uuid)
            }
            .setNegativeButton(getString(R.string.btn_cancel), null)
            .show()
    }

    private fun deleteBookFromFirestore(uuid: String) {
        db.collection("books")
            .document(uuid)
            .delete()
            .addOnSuccessListener {
                Toast.makeText(this, getString(R.string.delete_success), Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener {
                Toast.makeText(this, getString(R.string.delete_failure), Toast.LENGTH_SHORT).show()
            }
    }
}
