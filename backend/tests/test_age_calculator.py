import unittest
from datetime import date

from app.services.age_calculator import calculate_exact_age, evaluate_age_eligibility


class AgeCalculatorTests(unittest.TestCase):
    def test_exact_age_with_month_borrow(self) -> None:
        years, months, days = calculate_exact_age(date(2000, 8, 15), date(2026, 8, 1))
        self.assertEqual((years, months, days), (25, 11, 17))

    def test_exact_age_leap_year_february(self) -> None:
        years, months, days = calculate_exact_age(date(2004, 2, 29), date(2024, 3, 1))
        self.assertEqual((years, months, days), (20, 0, 1))

    def test_eligibility_check(self) -> None:
        eligible = evaluate_age_eligibility(
            dob=date(2002, 5, 10),
            cutoff_date=date(2026, 8, 1),
            min_age=18,
            max_age=27,
        )
        self.assertTrue(eligible.is_eligible)
        self.assertEqual(eligible.years, 24)

        overage = evaluate_age_eligibility(
            dob=date(1998, 1, 1),
            cutoff_date=date(2026, 8, 1),
            min_age=18,
            max_age=27,
        )
        self.assertFalse(overage.is_eligible)

    def test_cutoff_before_dob_raises(self) -> None:
        with self.assertRaises(ValueError):
            calculate_exact_age(date(2010, 1, 1), date(2009, 12, 31))


if __name__ == "__main__":
    unittest.main()
