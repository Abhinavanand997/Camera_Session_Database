package com.example.camerasession.ui

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.camerasession.databinding.ItemImageBinding
import java.io.File

class ImageAdapter(
    private val onImageDeleted: () -> Unit  // Callback to notify parent activity
) : RecyclerView.Adapter<ImageAdapter.ImageViewHolder>() {

    private var images = mutableListOf<File>()

    inner class ImageViewHolder(private val binding: ItemImageBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(imageFile: File) {
            binding.apply {
                tvImageName.text = imageFile.name

                Glide.with(binding.root.context)
                    .load(imageFile)
                    .centerCrop()
                    .into(ivImage)

                // Click to open in default gallery/image viewer
                root.setOnClickListener {
                    openImageInGallery(imageFile)
                }

                // Long press to delete image
                root.setOnLongClickListener {
                    showDeleteConfirmation(imageFile, adapterPosition)
                    true
                }
            }
        }

        private fun openImageInGallery(imageFile: File) {
            try {
                val context = binding.root.context

                // Create URI using FileProvider for security
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    imageFile
                )

                // Create intent to view image
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "image/*")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }

                context.startActivity(intent)

            } catch (e: Exception) {
                // Fallback - open with direct file URI
                val context = binding.root.context
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(Uri.fromFile(imageFile), "image/*")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }

                try {
                    context.startActivity(intent)
                } catch (ex: Exception) {
                    Toast.makeText(context, "No app found to view image", Toast.LENGTH_SHORT).show()
                }
            }
        }

        private fun showDeleteConfirmation(imageFile: File, position: Int) {
            val context = binding.root.context

            AlertDialog.Builder(context)
                .setTitle("Delete Image")
                .setMessage("Are you sure you want to permanently delete this image?\n\n${imageFile.name}")
                .setIcon(android.R.drawable.ic_dialog_alert)
                .setPositiveButton("Yes, Delete") { _, _ ->
                    deleteImage(imageFile, position)
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        private fun deleteImage(imageFile: File, position: Int) {
            val context = binding.root.context

            try {
                // Delete the actual file
                if (imageFile.exists() && imageFile.delete()) {
                    // Remove from adapter list
                    images.removeAt(position)
                    notifyItemRemoved(position)
                    notifyItemRangeChanged(position, images.size)

                    // Notify parent activity to update database
                    onImageDeleted()

                    Toast.makeText(context, "Image deleted successfully", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Failed to delete image", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(context, "Error deleting image: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ImageViewHolder {
        val binding = ItemImageBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ImageViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ImageViewHolder, position: Int) {
        holder.bind(images[position])
    }

    override fun getItemCount() = images.size

    fun updateImages(newImages: List<File>) {
        images = newImages.toMutableList()
        notifyDataSetChanged()
    }

    fun getCurrentImageCount(): Int = images.size
}
