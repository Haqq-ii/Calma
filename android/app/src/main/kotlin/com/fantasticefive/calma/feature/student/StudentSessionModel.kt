package com.fantasticefive.calma.feature.student

import androidx.lifecycle.ViewModel
import com.fantasticefive.calma.feature.auth.data.Role
import com.fantasticefive.calma.feature.auth.data.Session

/** Retain the synthetic journal across rotation and discard it on session changes. */
internal class StudentSessionModel : ViewModel() {
    private var owner: Session.Active? = null
    private var journal: StudentJournal? = null

    fun journalFor(session: Session, demo: Boolean): StudentJournal? {
        val next = (session as? Session.Active)?.takeIf { demo && it.role == Role.Student }
        if (next != owner) {
            owner = next
            journal = next?.let { StudentJournal() }
        }
        return journal
    }
}
