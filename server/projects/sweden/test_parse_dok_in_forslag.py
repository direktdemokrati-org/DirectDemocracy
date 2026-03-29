import unittest
from server.projects.sweden.get_chronjob import parse_dok_in_forslag


class TestParseDokInForslag(unittest.TestCase):

    def setUp(self):
        self.forslag_text = (
            "Riksdagen ställer sig bakom det som utskottet anför om att säga nej till att bygga "
            "höghastighetsjärnväg och tillkännager detta för regeringen.\n"
            "Därmed bifaller riksdagen motion 2022/23:6 av Thomas Morell m.fl. (SD, M, KD, L) och "
            "avslår motionerna "
            "2022/23:3 av Linda Westerlund Snecker m.fl. (V) yrkande 8, "
            "2022/23:9 av Daniel Helldén och Emma Berginger (båda MP) yrkande 2 i denna del, "
            "2022/23:304 av John E Weinerhall m.fl. (M), "
            "2022/23:698 av Niklas Sigvardsson m.fl. (S), "
            "2022/23:834 av Ulrika Heie m.fl. (C) yrkande 43, "
            "2022/23:1592 av Sofia Amloh m.fl. (S), "
            "2022/23:1715 av Johan Andersson m.fl. (S), "
            "2022/23:2140 av Gunilla Svantorp m.fl. (S) yrkandena 28 och 38 i denna del och "
            "2022/23:2175 av Per Bolund m.fl. (MP) yrkande 29 i denna del."
        )
        self.forslag_passed = True

    def test_all_documents_found(self):
        """Should find 1 bifallen motion + 9 avslagna motioner = 10 documents."""
        results = parse_dok_in_forslag(self.forslag_text, self.forslag_passed)
        self.assertEqual(len(results), 10)

    def test_bifallen_motion(self):
        """Motion 2022/23:6 should be bifallen (passed=True) and dok_type='motion'."""
        results = parse_dok_in_forslag(self.forslag_text, self.forslag_passed)
        bifallen = results[0]
        self.assertEqual(bifallen['dok_human_id'], '2022/23:6')
        self.assertEqual(bifallen['dok_type'], 'motion')
        self.assertTrue(bifallen['passed'])

    def test_all_avslagna_motioner_have_correct_dok_type(self):
        """All 9 avslagna motioner should be identified as dok_type='motion'."""
        results = parse_dok_in_forslag(self.forslag_text, self.forslag_passed)
        motioner = results[1:]

        expected_human_ids = [
            '2022/23:3',
            '2022/23:9',
            '2022/23:304',
            '2022/23:698',
            '2022/23:834',
            '2022/23:1592',
            '2022/23:1715',
            '2022/23:2140',
            '2022/23:2175',
        ]

        self.assertEqual(len(motioner), 9)

        for i, result in enumerate(motioner):
            with self.subTest(dok_human_id=result['dok_human_id']):
                self.assertEqual(result['dok_human_id'], expected_human_ids[i])
                self.assertEqual(
                    result['dok_type'], 'motion',
                    f"Expected dok_type='motion' for {result['dok_human_id']}, "
                    f"got '{result['dok_type']}'"
                )

    def test_all_avslagna_motioner_are_rejected(self):
        """Since the forslag passed and says 'avslår', all avslagna motioner should have passed=False."""
        results = parse_dok_in_forslag(self.forslag_text, self.forslag_passed)
        motioner = results[1:]

        for result in motioner:
            with self.subTest(dok_human_id=result['dok_human_id']):
                self.assertFalse(
                    result['passed'],
                    f"Expected passed=False for {result['dok_human_id']}, "
                    f"got {result['passed']}"
                )


if __name__ == '__main__':
    unittest.main()
