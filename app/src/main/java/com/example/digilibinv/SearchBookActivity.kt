package com.example.digilibinv

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.InputFilter
import android.text.TextWatcher
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class SearchBookActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore

    private lateinit var etSearchUuid: TextInputEditText
    private lateinit var tvStrictUuidNotice: TextView
    private lateinit var llCombinedFilters: LinearLayout

    private lateinit var tilAvailability: TextInputLayout
    private lateinit var etAvailability: TextInputEditText
    private lateinit var tilCondition: TextInputLayout
    private lateinit var etCondition: TextInputEditText
    private lateinit var tilLocation: TextInputLayout
    private lateinit var etLocation: TextInputEditText
    private lateinit var tilCategoryInput: TextInputLayout
    private lateinit var etCategoryInput: TextInputEditText
    private lateinit var cgCategories: ChipGroup

    private lateinit var btnSearch: Button
    private lateinit var btnReset: Button

    private lateinit var tvResultCount: TextView
    private lateinit var tvEmptyState: TextView
    private lateinit var rvSearchResults: RecyclerView

    private lateinit var bookAdapter: BookAdapter

    private val qrScanLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            val scannedUuid = result.data?.getStringExtra(MlKitScannerActivity.EXTRA_SCANNED_UUID)
            if (!scannedUuid.isNullOrBlank()) {
                etSearchUuid.setText(scannedUuid)
                performSearch()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_search_book)

        db = FirebaseFirestore.getInstance()

        bindViews()
        setupUuidLockAndWatcher()
        setupCategoryInput(etCategoryInput, cgCategories)
        setupRecyclerView()

        findViewById<ImageButton>(R.id.btnScanQr).setOnClickListener {
            val intent = Intent(this, MlKitScannerActivity::class.java)
            qrScanLauncher.launch(intent)
        }

        btnSearch.setOnClickListener {
            performSearch()
        }

        btnReset.setOnClickListener {
            resetFilters()
        }
    }

    private fun bindViews() {
        etSearchUuid = findViewById(R.id.etSearchUuid)
        tvStrictUuidNotice = findViewById(R.id.tvStrictUuidNotice)
        llCombinedFilters = findViewById(R.id.llCombinedFilters)

        tilAvailability = findViewById(R.id.tilAvailability)
        etAvailability = findViewById(R.id.etAvailability)
        tilCondition = findViewById(R.id.tilCondition)
        etCondition = findViewById(R.id.etCondition)
        tilLocation = findViewById(R.id.tilLocation)
        etLocation = findViewById(R.id.etLocation)
        tilCategoryInput = findViewById(R.id.tilCategoryInput)
        etCategoryInput = findViewById(R.id.etCategoryInput)
        cgCategories = findViewById(R.id.cgCategories)

        val allCapsFilter = arrayOf(InputFilter.AllCaps())
        etAvailability.filters = allCapsFilter
        etCondition.filters = allCapsFilter
        etLocation.filters = allCapsFilter
        etCategoryInput.filters = allCapsFilter

        btnSearch = findViewById(R.id.btnSearch)
        btnReset = findViewById(R.id.btnReset)

        tvResultCount = findViewById(R.id.tvResultCount)
        tvEmptyState = findViewById(R.id.tvEmptyState)
        rvSearchResults = findViewById(R.id.rvSearchResults)
    }

    private fun setupUuidLockAndWatcher() {
        etSearchUuid.filters = arrayOf(InputFilter.AllCaps())
        etSearchUuid.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val isUuidActive = !s.isNullOrBlank()
                tvStrictUuidNotice.visibility = if (isUuidActive) View.VISIBLE else View.GONE
                setCombinedFiltersEnabled(!isUuidActive)
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun setCombinedFiltersEnabled(enabled: Boolean) {
        tilAvailability.isEnabled = enabled
        tilCondition.isEnabled = enabled
        tilLocation.isEnabled = enabled
        tilCategoryInput.isEnabled = enabled
        etAvailability.isEnabled = enabled
        etCondition.isEnabled = enabled
        etLocation.isEnabled = enabled
        etCategoryInput.isEnabled = enabled
        llCombinedFilters.alpha = if (enabled) 1.0f else 0.4f
    }

    private fun setupRecyclerView() {
        bookAdapter = BookAdapter(emptyList())
        rvSearchResults.layoutManager = LinearLayoutManager(this)
        rvSearchResults.adapter = bookAdapter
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

    private fun performSearch() {
        // Convert any unsubmitted text in category input to chip
        addCategoryFromInput(etCategoryInput, cgCategories)

        val uuid = etSearchUuid.text.toString().trim()
        val availability = etAvailability.text.toString().trim().uppercase()
        val condition = etCondition.text.toString().trim().uppercase()
        val location = etLocation.text.toString().trim().uppercase()
        val categories = getCategoriesFromChips(cgCategories)

        // Rule 1: Mandatory at least ONE filter
        if (uuid.isEmpty() && availability.isEmpty() && condition.isEmpty() && location.isEmpty() && categories.isNullOrEmpty()) {
            Toast.makeText(this, getString(R.string.no_filters_error), Toast.LENGTH_SHORT).show()
            return
        }

        // Rule 2: Strict UUID Mode
        if (uuid.isNotEmpty()) {
            executeUuidSearch(uuid)
        } else {
            // Rule 3: Multi-Filter AND Mode with Uppercase Values
            executeMultiFilterSearch(availability, condition, location, categories)
        }
    }

    private fun executeUuidSearch(uuid: String) {
        db.collection("books")
            .document(uuid)
            .get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    val book = doc.toObject(Book::class.java)
                    if (book != null) {
                        displayResults(listOf(book), count = 1, isCapped = false)
                    } else {
                        displayResults(emptyList(), count = 0, isCapped = false)
                    }
                } else {
                    displayResults(emptyList(), count = 0, isCapped = false)
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, getString(R.string.search_error), Toast.LENGTH_SHORT).show()
            }
    }

    private fun executeMultiFilterSearch(
        availability: String,
        condition: String,
        location: String,
        categories: List<String>?
    ) {
        var query: Query = db.collection("books")

        if (availability.isNotEmpty()) {
            query = query.whereEqualTo("availability", availability)
        }
        if (condition.isNotEmpty()) {
            query = query.whereEqualTo("condition", condition)
        }
        if (location.isNotEmpty()) {
            query = query.whereEqualTo("physicalLocation", location)
        }
        if (!categories.isNullOrEmpty()) {
            query = query.whereArrayContainsAny("categories", categories)
        }

        // Try query with lastUpdated ordering and limit 50
        val orderedQuery = query.orderBy("lastUpdated", Query.Direction.DESCENDING).limit(50)

        orderedQuery.get()
            .addOnSuccessListener { snapshot ->
                val books = snapshot.toObjects(Book::class.java)
                displayResults(books, books.size, books.size >= 50)
            }
            .addOnFailureListener {
                // Fallback without orderBy if lastUpdated is unindexed or missing on old docs
                query.limit(50).get()
                    .addOnSuccessListener { snapshot ->
                        val books = snapshot.toObjects(Book::class.java)
                        displayResults(books, books.size, books.size >= 50)
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, getString(R.string.search_error), Toast.LENGTH_SHORT).show()
                    }
            }
    }

    private fun displayResults(books: List<Book>, count: Int, isCapped: Boolean) {
        bookAdapter.updateBooks(books)

        if (count > 0) {
            tvResultCount.visibility = View.VISIBLE
            tvEmptyState.visibility = View.GONE
            rvSearchResults.visibility = View.VISIBLE

            if (isCapped) {
                tvResultCount.text = getString(R.string.results_count_capped_format, count, 50)
            } else {
                tvResultCount.text = getString(R.string.results_count_format, count)
            }
        } else {
            tvResultCount.visibility = View.GONE
            tvEmptyState.visibility = View.VISIBLE
            rvSearchResults.visibility = View.GONE
        }
    }

    private fun resetFilters() {
        etSearchUuid.setText("")
        etAvailability.setText("")
        etCondition.setText("")
        etLocation.setText("")
        etCategoryInput.setText("")
        cgCategories.removeAllViews()

        tvStrictUuidNotice.visibility = View.GONE
        setCombinedFiltersEnabled(true)

        tvResultCount.visibility = View.GONE
        tvEmptyState.visibility = View.GONE
        bookAdapter.updateBooks(emptyList())
        rvSearchResults.visibility = View.GONE
    }
}
