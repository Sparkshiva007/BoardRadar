package com.boardradar.app.domain

import com.boardradar.app.data.local.MilestoneEntity
import com.boardradar.app.data.local.OpportunityEntity
import com.boardradar.app.data.local.TaskEntity
import java.util.UUID

/**
 * Generates realistic, milestone-aware competition task schedules scaled to the time remaining.
 * Tasks are always editable/deletable by the user and never auto-completed.
 */
object TaskScheduleGenerator {

    private data class TemplateStep(
        val title: String,
        val description: String,
        val fractionOfRemainingTime: Double,
        val priority: String
    )

    fun generateSuggestedTasks(
        opportunity: OpportunityEntity,
        milestones: List<MilestoneEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<TaskEntity> {
        val targetDeadline = opportunity.submissionDeadlineEpoch
            ?: milestones.filter { (it.dateEpoch ?: 0L) > nowMillis }.maxOfOrNull { it.dateEpoch ?: 0L }
            ?: opportunity.applicationDeadlineEpoch
            ?: (nowMillis + 30L * 86_400_000L)

        val remainingMs = (targetDeadline - nowMillis).coerceAtLeast(3L * 86_400_000L)
        val steps = templateForCategory(opportunity.category)

        return steps.mapIndexed { idx, step ->
            val offsetMs = (remainingMs * step.fractionOfRemainingTime).toLong()
            val due = (nowMillis + offsetMs).coerceAtMost(targetDeadline - 3_600_000L)
            TaskEntity(
                id = "task_${opportunity.id}_sug_${idx}_${UUID.randomUUID().toString().take(6)}",
                opportunityId = opportunity.id,
                title = step.title,
                description = step.description,
                dueDateEpoch = due,
                priority = step.priority,
                state = "PENDING",
                isSuggested = true,
                reminderEnabled = true,
                createdAtEpoch = nowMillis
            )
        }
    }

    private fun templateForCategory(category: String): List<TemplateStep> = when (category) {
        "PCB Design" -> listOf(
            TemplateStep("Read official rules & DFM constraints", "Verify layer limits, fab specs, BOM rules, and deliverable checklist.", 0.08, "HIGH"),
            TemplateStep("Finalise schematic architecture", "Select MCU/ICs, power rails, protection, and connector pinouts.", 0.28, "HIGH"),
            TemplateStep("Complete PCB layout & routing", "Check impedance, ground planes, decoupling, and thermal relief.", 0.56, "HIGH"),
            TemplateStep("Run DRC/ERC & order fabrication", "Export Gerbers, CPL, and BOM; double-check footprints.", 0.72, "CRITICAL"),
            TemplateStep("Assemble, test & capture measurements", "Bring-up power rails, validate core specs, document waveforms.", 0.86, "HIGH"),
            TemplateStep("Prepare demo video & final report", "Record working hardware walkthrough and package schematics.", 0.94, "HIGH"),
            TemplateStep("Submit final project before deadline", "Upload deliverables and confirm submission receipt.", 0.99, "CRITICAL")
        )
        "Robotics" -> listOf(
            TemplateStep("Read competition rules & arena specs", "Note size, weight, battery, and safety restrictions.", 0.08, "HIGH"),
            TemplateStep("Finalise mechanical & electronics concept", "Draft block diagram, actuators, sensors, and compute budget.", 0.22, "HIGH"),
            TemplateStep("Prepare proposal / abstract", "Summarise novelty, kinematics/control approach, and BOM.", 0.35, "HIGH"),
            TemplateStep("Design circuits & order components", "Order motors, drivers, IMUs, and structural parts with buffer time.", 0.50, "HIGH"),
            TemplateStep("Fabricate chassis & assemble prototype", "Wire harnesses cleanly and verify power distribution.", 0.68, "HIGH"),
            TemplateStep("Firmware, control loop & field testing", "Tune PID/navigation, log edge-case failures, iterate.", 0.84, "CRITICAL"),
            TemplateStep("Record demonstration video", "Capture unedited run demonstrating required tasks.", 0.93, "HIGH"),
            TemplateStep("Submit final documentation & repo", "Include CAD, schematics, firmware, and test results.", 0.99, "CRITICAL")
        )
        else -> listOf(
            TemplateStep("Read official rules & judging rubric", "List mandatory deliverables, hardware constraints, and IP terms.", 0.08, "HIGH"),
            TemplateStep("Finalise project concept & abstract", "Define problem statement, architecture, and measurable target.", 0.22, "HIGH"),
            TemplateStep("Design circuit & BOM / hardware request", "Verify dev-board peripherals, sensors, and power budget.", 0.40, "HIGH"),
            TemplateStep("Assemble prototype & bring-up firmware", "Validate peripherals incrementally with serial/scope logs.", 0.64, "HIGH"),
            TemplateStep("Run verification & stress tests", "Benchmark latency, power draw, or accuracy against claims.", 0.80, "HIGH"),
            TemplateStep("Record demo video & write technical report", "Show real hardware operating; publish clear build guide.", 0.92, "HIGH"),
            TemplateStep("Submit project before cutoff", "Verify time zone conversion and archive confirmation screenshot.", 0.99, "CRITICAL")
        )
    }
}
