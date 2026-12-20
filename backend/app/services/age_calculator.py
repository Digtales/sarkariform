"""Exact calendar Age Calculator for government exam eligibility."""

from __future__ import annotations

import calendar
from datetime import date
from typing import Optional

from app.models.schemas import AgeCheckResponse


def calculate_exact_age(dob: date, cutoff_date: date) -> tuple[int, int, int]:
    """Return exact (years, months, days) completed as of cutoff_date."""
    if cutoff_date < dob:
        raise ValueError("Cut-off date cannot be earlier than date of birth.")

    years = cutoff_date.year - dob.year
    months = cutoff_date.month - dob.month
    days = cutoff_date.day - dob.day

    if days < 0:
        months -= 1
        # Borrow days from the month preceding cutoff_date
        prev_month = cutoff_date.month - 1 if cutoff_date.month > 1 else 12
        prev_year = cutoff_date.year if cutoff_date.month > 1 else cutoff_date.year - 1
        days_in_prev_month = calendar.monthrange(prev_year, prev_month)[1]
        days += days_in_prev_month

    if months < 0:
        years -= 1
        months += 12

    return years, months, days


def evaluate_age_eligibility(
    dob: date,
    cutoff_date: date,
    min_age: Optional[int] = None,
    max_age: Optional[int] = None,
) -> AgeCheckResponse:
    years, months, days = calculate_exact_age(dob, cutoff_date)
    formatted = f"{years} Years, {months} Months, {days} Days"

    is_eligible: Optional[bool] = None
    reason = "Age calculated against cut-off date."

    if min_age is not None or max_age is not None:
        too_young = min_age is not None and years < min_age
        # Candidate exceeds max_age if years > max_age, or equals max_age with extra months/days?
        # Standard Indian exam rule checks age <= max_age on cutoff date (strictly > max_age years,
        # or > max_age years + 0m 0d depending on notification; here we check years >= min_age and years <= max_age,
        # and note exact months/days if at boundary).
        too_old = max_age is not None and (
            years > max_age or (years == max_age and (months > 0 or days > 0))
        )
        if too_young:
            is_eligible = False
            reason = f"Underage: minimum required age is {min_age} years."
        elif too_old:
            is_eligible = False
            reason = (
                f"Overage for general category (max {max_age} years); "
                "check category age relaxation if applicable."
            )
        else:
            is_eligible = True
            reason = "Eligible as per general age criteria."

    return AgeCheckResponse(
        years=years,
        months=months,
        days=days,
        formatted=formatted,
        is_eligible=is_eligible,
        eligibility_reason=reason,
    )
