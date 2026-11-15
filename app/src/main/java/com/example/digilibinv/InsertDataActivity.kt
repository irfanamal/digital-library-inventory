package com.example.digilibinv

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.InputFilter
import android.text.TextWatcher
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.ImageButton
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore

class InsertDataActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore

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
        setContentView(R.layout.activity_insert_data)

        db = FirebaseFirestore.getInstance()

        // Bind UI elements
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
        val etCategoryInput = findViewById<TextInputEditText>(R.id.etCategoryInput)
        val cgCategories = findViewById<ChipGroup>(R.id.cgCategories)
        val etLocation = findViewById<TextInputEditText>(R.id.etLocation)

        val allCapsFilter = arrayOf(InputFilter.AllCaps())
        etCondition.filters = allCapsFilter
        etAvailability.filters = allCapsFilter
        etCategoryInput.filters = allCapsFilter
        etLocation.filters = allCapsFilter
        val etNumCopies = findViewById<TextInputEditText>(R.id.etNumCopies)
        val btnSave = findViewById<Button>(R.id.btnSave)

        setupCategoryInput(etCategoryInput, cgCategories)

        btnSearch.setOnClickListener {
            val uuidToSearch = etSearchUuid.text.toString().trim()
            if (uuidToSearch.isNotEmpty()) {
                searchAndPopulate(uuidToSearch, etTitle, etAuthor, etYear, etPublisher, etCondition, etAvailability, cgCategories, etLocation)
            }
        }

        btnSave.setOnClickListener {
            // Convert any remaining text in category input box into a chip before saving
            addCategoryFromInput(etCategoryInput, cgCategories)

            val title = etTitle.text.toString().trim()
            val author = etAuthor.text.toString().trim()
            val yearStr = etYear.text.toString().trim()
            val publisher = etPublisher.text.toString().trim()
            val condition = etCondition.text.toString().trim().uppercase()
            val availability = etAvailability.text.toString().trim().uppercase()
            val location = etLocation.text.toString().trim().uppercase()
            val numCopiesStr = etNumCopies.text.toString().trim()

            if (title.isNotEmpty() && condition.isNotEmpty() && availability.isNotEmpty()) {
                val numCopies = numCopiesStr.toIntOrNull() ?: 1

                if (numCopies < 1) {
                    Toast.makeText(this, getString(R.string.invalid_copies), Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                val authorVal = author.ifEmpty { null }
                val yearVal = yearStr.toIntOrNull()
                val publisherVal = publisher.ifEmpty { null }
                val locationVal = location.ifEmpty { null }
                val categories = getCategoriesFromChips(cgCategories)

                saveBooksInBatch(title, authorVal, yearVal, publisherVal, condition, availability, categories, locationVal, numCopies)
            } else {
                Toast.makeText(this, getString(R.string.empty_fields), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupCategoryInput(inputEdit: TextInputEditText, chipGroup: ChipGroup) {
        val addAction = {
            addCategoryFromInput(inputEdit, chipGroup)
        }

        inputEdit.setOnEditorActionListener { _, actionId, event ->
            if (actionId == EditorInfo.IME_ACTION_DONE || actionId == EditorInfo.IME_ACTION_NEXT ||
                (event != null && event.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN)) {
                addAction()
                true
            } else {
                false
            }
        }

        inputEdit.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                if (s != null && s.contains(",")) {
                    addAction()
                }
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        inputEdit.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                addAction()
            }
        }
    }

    private fun addCategoryFromInput(inputEdit: TextInputEditText, chipGroup: ChipGroup) {
        val input = inputEdit.text.toString().trim()
        if (input.isNotEmpty()) {
            val items = input.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            for (item in items) {
                addCategoryChip(item, chipGroup)
            }
            inputEdit.setText("")
        }
    }

    private fun addCategoryChip(categoryText: String, chipGroup: ChipGroup) {
        val cleanText = categoryText.trim().uppercase()
        if (cleanText.isEmpty()) return

        for (i in 0 until chipGroup.childCount) {
            val child = chipGroup.getChildAt(i) as? Chip
            if (child?.text.toString().equals(cleanText, ignoreCase = true)) {
                return
            }
        }

        val chip = Chip(this).apply {
            text = cleanText
            isCloseIconVisible = true
            setOnCloseIconClickListener {
                chipGroup.removeView(this)
            }
        }
        chipGroup.addView(chip)
    }

    private fun getCategoriesFromChips(chipGroup: ChipGroup): List<String>? {
        val list = mutableListOf<String>()
        for (i in 0 until chipGroup.childCount) {
            val chip = chipGroup.getChildAt(i) as? Chip
            chip?.text?.toString()?.let {
                if (it.isNotBlank()) list.add(it)
            }
        }
        return if (list.isNotEmpty()) list else null
    }

    private fun searchAndPopulate(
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
                        etTitle.setText(it.title)
                        etAuthor.setText(it.author ?: "")
                        etYear.setText(it.year?.toString() ?: "")
                        etPublisher.setText(it.publisher ?: "")
                        etCondition.setText(it.condition)
                        etAvailability.setText(it.availability)
                        etLocation.setText(it.physicalLocation ?: "")

                        cgCategories.removeAllViews()
                        it.categories?.forEach { category ->
                            addCategoryChip(category, cgCategories)
                        }
                    }
                } else {
                    Toast.makeText(this, getString(R.string.uuid_not_found), Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, getString(R.string.search_error), Toast.LENGTH_SHORT).show()
            }
    }

    private fun saveBooksInBatch(
        title: String,
        author: String?,
        year: Int?,
        publisher: String?,
        condition: String,
        availability: String,
        categories: List<String>?,
        location: String?,
        numCopies: Int
    ) {
        val batch = db.batch()
        val timestamp = Timestamp.now()

        for (i in 1..numCopies) {
            val shortId = ShortIdGenerator.generate()
            val book = Book(
                uuid = shortId,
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
            val docRef = db.collection("books").document(shortId)
            batch.set(docRef, book)
        }

        batch.commit()
            .addOnSuccessListener {
                Toast.makeText(this, getString(R.string.save_success), Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener {
                Toast.makeText(this, getString(R.string.save_failure), Toast.LENGTH_SHORT).show()
            }
    }
}
