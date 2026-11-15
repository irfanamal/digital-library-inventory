package com.example.digilibinv

import android.content.Intent
import android.os.Bundle
import android.text.InputFilter
import android.widget.Button
import android.widget.ImageButton
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.firestore.FirebaseFirestore

class DeleteBookActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private var currentBookUuid: String? = null

    private val qrScanLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            val scannedUuid = result.data?.getStringExtra(MlKitScannerActivity.EXTRA_SCANNED_UUID)
            if (!scannedUuid.isNullOrBlank()) {
                findViewById<TextInputEditText>(R.id.etSearchUuid).setText(scannedUuid)
                findViewById<Button>(R.id.btnSearch).performClick()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_delete_book)

        db = FirebaseFirestore.getInstance()

        val etSearchUuid = findViewById<TextInputEditText>(R.id.etSearchUuid)
        etSearchUuid.filters = arrayOf(InputFilter.AllCaps())
        val btnSearch = findViewById<Button>(R.id.btnSearch)
        val btnScanQr = findViewById<ImageButton>(R.id.btnScanQr)

        btnScanQr.setOnClickListener {
            val intent = Intent(this, MlKitScannerActivity::class.java)
            qrScanLauncher.launch(intent)
        }

        val etTitle = findViewById<TextInputEditText>(R.id.etTitle)
        val etAuthor = findViewById<TextInputEditText>(R.id.etAuthor)
        val etYear = findViewById<TextInputEditText>(R.id.etYear)
        val etPublisher = findViewById<TextInputEditText>(R.id.etPublisher)
        val etCondition = findViewById<TextInputEditText>(R.id.etCondition)
        val etAvailability = findViewById<TextInputEditText>(R.id.etAvailability)
        val cgCategories = findViewById<ChipGroup>(R.id.cgCategories)
        val etLocation = findViewById<TextInputEditText>(R.id.etLocation)
        val btnDelete = findViewById<Button>(R.id.btnDelete)

        btnSearch.setOnClickListener {
            val uuidToSearch = etSearchUuid.text.toString().trim()
            if (uuidToSearch.isNotEmpty()) {
                fetchBookDetails(uuidToSearch, etTitle, etAuthor, etYear, etPublisher, etCondition, etAvailability, cgCategories, etLocation)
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
        cgCategories: ChipGroup,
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
                        etLocation.setText(it.physicalLocation ?: "")

                        cgCategories.removeAllViews()
                        it.categories?.forEach { category ->
                            addReadOnlyCategoryChip(category, cgCategories)
                        }

                        Toast.makeText(this, "Book found!", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    currentBookUuid = null
                    Toast.makeText(this, getString(R.string.uuid_not_found), Toast.LENGTH_SHORT).show()
                    clearFields(etTitle, etAuthor, etYear, etPublisher, etCondition, etAvailability, etLocation)
                    cgCategories.removeAllViews()
                }
            }
            .addOnFailureListener {
                currentBookUuid = null
                Toast.makeText(this, getString(R.string.search_error), Toast.LENGTH_SHORT).show()
                cgCategories.removeAllViews()
            }
    }

    private fun addReadOnlyCategoryChip(categoryText: String, chipGroup: ChipGroup) {
        val cleanText = categoryText.trim()
        if (cleanText.isEmpty()) return

        val chip = Chip(this).apply {
            text = cleanText
            isCloseIconVisible = false
            isClickable = false
            isFocusable = false
        }
        chipGroup.addView(chip)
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
