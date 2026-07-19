package com.example.digilibinv

import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore

class UpdateBookActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private var currentBookUuid: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_update_book)

        db = FirebaseFirestore.getInstance()

        // Bind UI elements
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
        val btnUpdate = findViewById<Button>(R.id.btnUpdate)

        btnSearch.setOnClickListener {
            val uuidToSearch = etSearchUuid.text.toString().trim()
            if (uuidToSearch.isNotEmpty()) {
                fetchBookDetails(uuidToSearch, etTitle, etAuthor, etYear, etPublisher, etCondition, etAvailability, etCategories, etLocation)
            }
        }

        btnUpdate.setOnClickListener {
            val uuid = currentBookUuid
            if (uuid == null) {
                Toast.makeText(this, getString(R.string.fetch_first), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val title = etTitle.text.toString().trim()
            val author = etAuthor.text.toString().trim()
            val yearStr = etYear.text.toString().trim()
            val publisher = etPublisher.text.toString().trim()
            val condition = etCondition.text.toString().trim()
            val availability = etAvailability.text.toString().trim()
            val categoriesStr = etCategories.text.toString().trim()
            val location = etLocation.text.toString().trim()

            if (title.isNotEmpty() && condition.isNotEmpty() && availability.isNotEmpty()) {
                val authorVal = author.ifEmpty { null }
                val yearVal = yearStr.toIntOrNull()
                val publisherVal = publisher.ifEmpty { null }
                val locationVal = location.ifEmpty { null }
                val categories = if (categoriesStr.isNotEmpty()) {
                    categoriesStr.split(",").map { it.trim() }
                } else {
                    null
                }

                updateBookInFirestore(uuid, title, authorVal, yearVal, publisherVal, condition, availability, categories, locationVal)
            } else {
                Toast.makeText(this, getString(R.string.empty_fields), Toast.LENGTH_SHORT).show()
            }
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
                }
            }
            .addOnFailureListener {
                currentBookUuid = null
                Toast.makeText(this, getString(R.string.search_error), Toast.LENGTH_SHORT).show()
            }
    }

    private fun updateBookInFirestore(
        uuid: String,
        title: String,
        author: String?,
        year: Int?,
        publisher: String?,
        condition: String,
        availability: String,
        categories: List<String>?,
        location: String?
    ) {
        val timestamp = Timestamp.now()
        val book = Book(
            uuid = uuid,
            title = title,
            author = author,
            year = year,
            publisher = publisher,
            condition = condition,
            availability = availability,
            categories = categories,
            physicalLocation = location,
            lastUpdated = timestamp
        )

        db.collection("books")
            .document(uuid)
            .set(book) // Overwrite the existing document with new data
            .addOnSuccessListener {
                Toast.makeText(this, getString(R.string.update_success), Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener {
                Toast.makeText(this, getString(R.string.update_failure), Toast.LENGTH_SHORT).show()
            }
    }
}
