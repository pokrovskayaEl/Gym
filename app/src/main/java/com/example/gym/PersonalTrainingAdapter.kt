package com.example.gym

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.*

class PersonalTrainingAdapter(
    private var trainings: List<PersonalTraining>,
    private val onItemClick: (PersonalTraining) -> Unit
) : RecyclerView.Adapter<PersonalTrainingAdapter.TrainingViewHolder>() {

    class TrainingViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val titleTextView: TextView = itemView.findViewById(R.id.titleTextView)
        val dateTextView: TextView = itemView.findViewById(R.id.dateTextView)
        val descriptionTextView: TextView = itemView.findViewById(R.id.descriptionTextView)
        val exercisesCountTextView: TextView = itemView.findViewById(R.id.exercisesCountTextView)
        val muscleGroupsTextView: TextView = itemView.findViewById(R.id.muscleGroupsTextView)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TrainingViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_personal_training, parent, false)
        return TrainingViewHolder(view)
    }

    override fun onBindViewHolder(holder: TrainingViewHolder, position: Int) {
        val training = trainings[position]
        val dateFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())

        holder.titleTextView.text = training.title
        holder.dateTextView.text = dateFormat.format(training.date.toDate())
        holder.descriptionTextView.text = training.description
        holder.exercisesCountTextView.text = training.exercises.size.toString()

        val muscleGroups = training.exercises
            .map { it.muscleGroup }
            .distinct()
            .joinToString(", ")

        holder.muscleGroupsTextView.text = "Группы мышц: $muscleGroups"

        holder.itemView.setOnClickListener {
            onItemClick(training)
        }
    }

    override fun getItemCount() = trainings.size

    fun updateData(newTrainings: List<PersonalTraining>) {
        trainings = newTrainings
        notifyDataSetChanged()
    }
}