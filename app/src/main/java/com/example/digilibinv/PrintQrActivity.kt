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
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.firestore.FirebaseFirestore

class PrintQrActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore

    private lateinit var etCols: TextInputEditText
    private lateinit var etRows: TextInputEditText

    private lateinit var btnLoadUnprinted: Button
    private lateinit var btnLoadAll: Button

    private lateinit var etUuidInput: TextInputEditText
    private lateinit var btnScanQr: ImageButton
    private lateinit var cgPrintUuids: ChipGroup
    private lateinit var tvQueueSummary: TextView
    private lateinit var btnClearQueue: Button

    private lateinit var tvPreviewHeader: TextView
    private lateinit var previewView: LabelSheetPreviewView
    private lateinit var btnPrintPdf: Button

    private val queuedUuids: LinkedHashSet<String> = LinkedHashSet()

    private val qrScanLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            val scannedUuid = result.data?.getStringExtra(MlKitScannerActivity.EXTRA_SCANNED_UUID)
            if (!scannedUuid.isNullOrBlank()) {
                addUuidToQueue(scannedUuid)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_print_qr)

        db = FirebaseFirestore.getInstance()

        bindViews()
        setupGridDimensionWatchers()
        setupUuidInputAndScanner()

        btnLoadUnprinted.setOnClickListener {
            loadBooksFromFirestore(unprintedOnly = true)
        }

        btnLoadAll.setOnClickListener {
            loadBooksFromFirestore(unprintedOnly = false)
        }

        btnClearQueue.setOnClickListener {
            queuedUuids.clear()
            refreshQueueUI()
        }

        btnPrintPdf.setOnClickListener {
            handlePrintPdf()
        }

        // Auto-load unprinted books on initial open
        loadBooksFromFirestore(unprintedOnly = true)
    }

    private fun bindViews() {
        etCols = findViewById(R.id.etCols)
        etRows = findViewById(R.id.etRows)

        btnLoadUnprinted = findViewById(R.id.btnLoadUnprinted)
        btnLoadAll = findViewById(R.id.btnLoadAll)

        etUuidInput = findViewById(R.id.etUuidInput)
        btnScanQr = findViewById(R.id.btnScanQr)
        cgPrintUuids = findViewById(R.id.cgPrintUuids)
        tvQueueSummary = findViewById(R.id.tvQueueSummary)
        btnClearQueue = findViewById(R.id.btnClearQueue)

        tvPreviewHeader = findViewById(R.id.tvPreviewHeader)
        previewView = findViewById(R.id.previewView)
        btnPrintPdf = findViewById(R.id.btnPrintPdf)
    }

    private fun setupGridDimensionWatchers() {
        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                updateLivePreview()
            }
            override fun afterTextChanged(s: Editable?) {}
        }

        etCols.addTextChangedListener(watcher)
        etRows.addTextChangedListener(watcher)
    }

    private fun setupUuidInputAndScanner() {
        etUuidInput.filters = arrayOf(InputFilter.AllCaps())

        val addAction = {
            val input = etUuidInput.text.toString().trim().uppercase()
            if (input.isNotEmpty()) {
                val items = input.split(",").map { it.trim().uppercase() }.filter { it.isNotEmpty() }
                for (item in items) {
                    addUuidToQueue(item)
                }
                etUuidInput.setText("")
            }
        }

        etUuidInput.setOnEditorActionListener { _, actionId, event ->
            if (actionId == EditorInfo.IME_ACTION_DONE || actionId == EditorInfo.IME_ACTION_NEXT ||
                (event != null && event.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN)) {
                addAction()
                true
            } else {
                false
            }
        }

        etUuidInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                if (s != null && s.contains(",")) {
                    addAction()
                }
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        btnScanQr.setOnClickListener {
            val intent = Intent(this, MlKitScannerActivity::class.java)
            qrScanLauncher.launch(intent)
        }
    }

    private fun addUuidToQueue(uuid: String) {
        val cleanUuid = uuid.trim().uppercase()
        if (cleanUuid.isNotEmpty()) {
            queuedUuids.add(cleanUuid)
            refreshQueueUI()
        }
    }

    private fun loadBooksFromFirestore(unprintedOnly: Boolean) {
        var query = db.collection("books").limit(200)
        if (unprintedOnly) {
            query = query.whereEqualTo("qrPrinted", false)
        }

        query.get()
            .addOnSuccessListener { snapshot ->
                val books = snapshot.toObjects(Book::class.java)
                val newUuids = books.map { it.uuid }.filter { it.isNotBlank() }
                queuedUuids.addAll(newUuids)
                refreshQueueUI()

                if (newUuids.isEmpty()) {
                    Toast.makeText(this, getString(R.string.no_unprinted_books), Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, getString(R.string.search_error), Toast.LENGTH_SHORT).show()
            }
    }

    private fun refreshQueueUI() {
        cgPrintUuids.removeAllViews()

        val list = queuedUuids.toList()
        tvQueueSummary.text = getString(R.string.queue_summary_format, list.size)

        // Show up to top 30 chips to keep UI responsive
        val displayCount = minOf(30, list.size)
        for (i in 0 until displayCount) {
            val uuid = list[i]
            val chip = Chip(this).apply {
                text = uuid
                isCloseIconVisible = true
                setOnCloseIconClickListener {
                    queuedUuids.remove(uuid)
                    refreshQueueUI()
                }
            }
            cgPrintUuids.addView(chip)
        }

        if (list.size > 30) {
            val summaryChip = Chip(this).apply {
                text = "+ ${list.size - 30} more in queue"
                isCloseIconVisible = false
                isClickable = false
            }
            cgPrintUuids.addView(summaryChip)
        }

        updateLivePreview()
    }

    private fun getColsInput(): Int = etCols.text.toString().toIntOrNull() ?: 6
    private fun getRowsInput(): Int = etRows.text.toString().toIntOrNull() ?: 8

    private fun updateLivePreview() {
        val cols = maxOf(1, getColsInput())
        val rows = maxOf(1, getRowsInput())
        val list = queuedUuids.toList()

        tvPreviewHeader.text = getString(R.string.live_preview_header, cols, rows, list.size)
        previewView.updatePreview(cols, rows, list)
    }

    private fun handlePrintPdf() {
        val list = queuedUuids.toList()
        if (list.isEmpty()) {
            Toast.makeText(this, getString(R.string.no_selection_error), Toast.LENGTH_SHORT).show()
            return
        }

        val cols = maxOf(1, getColsInput())
        val rows = maxOf(1, getRowsInput())

        // Update Firestore to true immediately when generate is clicked
        val batch = db.batch()
        list.forEach { uuid ->
            val ref = db.collection("books").document(uuid)
            batch.update(ref, "qrPrinted", true)
        }
        batch.commit()
            .addOnSuccessListener {
                queuedUuids.clear()
                refreshQueueUI()
                Toast.makeText(this, "QR labels generated & marked as printed!", Toast.LENGTH_SHORT).show()
            }

        // Launch system print engine
        QrPdfGenerator.printOrSavePdf(this, list, cols, rows)
    }
}
