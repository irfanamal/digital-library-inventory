package com.example.digilibinv

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup

class BookAdapter(private var books: List<Book> = emptyList()) :
    RecyclerView.Adapter<BookAdapter.BookViewHolder>() {

    class BookViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvBookTitle: TextView = itemView.findViewById(R.id.tvBookTitle)
        val tvBookUuid: TextView = itemView.findViewById(R.id.tvBookUuid)
        val tvBookAuthorYear: TextView = itemView.findViewById(R.id.tvBookAuthorYear)
        val tvBookAvailability: TextView = itemView.findViewById(R.id.tvBookAvailability)
        val tvBookCondition: TextView = itemView.findViewById(R.id.tvBookCondition)
        val tvBookPublisher: TextView = itemView.findViewById(R.id.tvBookPublisher)
        val tvBookLocation: TextView = itemView.findViewById(R.id.tvBookLocation)
        val cgItemCategories: ChipGroup = itemView.findViewById(R.id.cgItemCategories)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BookViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_book_result, parent, false)
        return BookViewHolder(view)
    }

    override fun onBindViewHolder(holder: BookViewHolder, position: Int) {
        val book = books[position]

        holder.tvBookTitle.text = book.title
        holder.tvBookUuid.text = "UUID: ${book.uuid}"

        val authorStr = book.author?.ifEmpty { "Unknown Author" } ?: "Unknown Author"
        val yearStr = book.year?.let { " ($it)" } ?: ""
        holder.tvBookAuthorYear.text = "$authorStr$yearStr"

        holder.tvBookAvailability.text = "Status: ${book.availability}"
        holder.tvBookCondition.text = "Condition: ${book.condition}"

        val publisherText = if (!book.publisher.isNullOrEmpty()) "Publisher: ${book.publisher}" else "Publisher: N/A"
        holder.tvBookPublisher.text = publisherText

        val locationText = if (!book.physicalLocation.isNullOrEmpty()) "Location: ${book.physicalLocation}" else "Location: N/A"
        holder.tvBookLocation.text = locationText

        holder.cgItemCategories.removeAllViews()
        book.categories?.forEach { category ->
            if (category.isNotBlank()) {
                val chip = Chip(holder.itemView.context).apply {
                    text = category
                    isCloseIconVisible = false
                    isClickable = false
                    isFocusable = false
                }
                holder.cgItemCategories.addView(chip)
            }
        }
    }

    override fun getItemCount(): Int = books.size

    fun updateBooks(newBooks: List<Book>) {
        books = newBooks
        notifyDataSetChanged()
    }
}
