package com.example.shoppingapp

import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.RatingBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.shoppingapp.data.Review
import com.example.shoppingapp.data.ReviewRepository
import com.example.shoppingapp.data.UserRepository
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.TextInputEditText
import android.widget.TextView

class ReviewActivity : AppCompatActivity() {

    private val reviewRepository = ReviewRepository()
    private var productId: Int = -1
    private var userId: Int = 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_review)

        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = getString(R.string.title_review)
        }

        productId = intent.getIntExtra("productId", -1)
        userId    = UserRepository.currentUserId

        val ratingBar          = findViewById<RatingBar>(R.id.ratingBar)
        val commentEditText    = findViewById<TextInputEditText>(R.id.commentEditText)
        val submitButton       = findViewById<MaterialButton>(R.id.submitReviewButton)
        val existingReviewCard = findViewById<MaterialCardView>(R.id.existingReviewCard)
        val reviewTextView     = findViewById<TextView>(R.id.reviewTextView)

        // Populate existing review if present
        val existing = reviewRepository.getReview(productId, userId)
        if (existing != null) {
            ratingBar.rating          = existing.rating
            commentEditText.setText(existing.comment)
            showReview(existingReviewCard, reviewTextView, existing.rating, existing.comment)
        }

        submitButton.setOnClickListener {
            val rating  = ratingBar.rating
            val comment = commentEditText.text.toString().trim()

            if (rating == 0f) {
                Toast.makeText(this, "Please select a rating", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (comment.isEmpty()) {
                Toast.makeText(this, "Please write a comment", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val review = Review(
                reviewId  = System.currentTimeMillis().toInt(),
                productId = productId,
                userId    = userId,
                rating    = rating,
                comment   = comment
            )
            reviewRepository.submitReview(review)
            showReview(existingReviewCard, reviewTextView, rating, comment)
            Toast.makeText(this, getString(R.string.success_review_submitted), Toast.LENGTH_SHORT).show()
        }
    }

    private fun showReview(card: MaterialCardView, textView: TextView, rating: Float, comment: String) {
        card.visibility  = View.VISIBLE
        textView.text    = getString(R.string.review_display, rating, comment)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> { onBackPressedDispatcher.onBackPressed(); true }
            else -> super.onOptionsItemSelected(item)
        }
    }
}
