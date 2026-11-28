package org.delcom.ifs25051springbootcashflow.adapter;

import org.delcom.ifs25051springbootcashflow.adapter.presenter.FinancePresenter;
import org.delcom.ifs25051springbootcashflow.domain.entity.SortOption;
import org.delcom.ifs25051springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25051springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25051springbootcashflow.domain.entity.TransactionTypeFilter;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FinancePresenterTest {

    private final FinancePresenter presenter = new FinancePresenter();

    private static Transaction income() {
        return new Transaction(1, 1, "Gaji", 1_000_000L, TransactionType.INCOME,
                null, LocalDateTime.of(2026, 11, 12, 9, 5));
    }

    private static Transaction expense() {
        return new Transaction(2, 1, "Makan", 25_000L, TransactionType.EXPENSE);
    }

    @Test
    void formatMoneyUsesCommaThousandsAndTwoDecimals() {
        assertEquals("Rp 1,000,000.00", presenter.formatMoney(1_000_000L));
        assertEquals("Rp 4,975,000.00", presenter.formatMoney(4_975_000L));
        assertEquals("Rp 0.00", presenter.formatMoney(0L));
        assertEquals("Rp 999.00", presenter.formatMoney(999L));
        assertEquals("Rp -5,000.00", presenter.formatMoney(-5_000L));
    }

    @Test
    void formatTypeAndLine() {
        assertEquals("Pemasukan", presenter.formatType(TransactionType.INCOME));
        assertEquals("Pengeluaran", presenter.formatType(TransactionType.EXPENSE));
        assertEquals("[1] Gaji | Rp 1,000,000.00 | [Pemasukan]", presenter.format(income()));
        assertEquals("[2] Makan | Rp 25,000.00 | [Pengeluaran]", presenter.format(expense()));
    }

    @Test
    void formatBalanceAndDate() {
        assertEquals("Saldo: Rp 4,975,000.00", presenter.formatBalance(4_975_000L));
        assertEquals("12/11/2026 09:05", presenter.formatCreatedAt(income()));
    }

    @Test
    void formatSortOptionHasLabelForEveryOption() {
        for (SortOption option : SortOption.values()) {
            assertEquals(false, presenter.formatSortOption(option).isBlank());
        }
        assertEquals("Pemasukan dulu", presenter.formatSortOption(SortOption.INCOME_FIRST));
        assertEquals("Pengeluaran dulu", presenter.formatSortOption(SortOption.EXPENSE_FIRST));
        assertEquals("Jumlah: terkecil dulu", presenter.formatSortOption(SortOption.AMOUNT_ASC));
        assertEquals("Jumlah: terbesar dulu", presenter.formatSortOption(SortOption.AMOUNT_DESC));
    }

    @Test
    void listFormattersHandleEmptyAndFilledLists() {
        List<Transaction> list = List.of(income(), expense());
        assertEquals("Daftar Transaksi:\n- Data transaksi belum tersedia!", presenter.showTransactions(List.of()));
        assertEquals("Daftar Transaksi:\n[1] Gaji | Rp 1,000,000.00 | [Pemasukan]\n"
                + "[2] Makan | Rp 25,000.00 | [Pengeluaran]", presenter.showTransactions(list));
        assertEquals("Hasil Pencarian: \"x\"\n- Transaksi tidak ditemukan!",
                presenter.showSearchResults(List.of(), "x"));
        assertEquals("Hasil Pencarian: \"Gaji\"\n[1] Gaji | Rp 1,000,000.00 | [Pemasukan]",
                presenter.showSearchResults(List.of(income()), "Gaji"));
        assertEquals("Daftar Transaksi (Terurut):\n- Data transaksi belum tersedia!",
                presenter.showSortedTransactions(List.of()));
    }

    @Test
    void messages() {
        assertEquals("Berhasil menambah transaksi: [1] Gaji | Rp 1,000,000.00 | [Pemasukan]",
                presenter.showAddSuccess(income()));
        assertEquals("Berhasil menghapus transaksi.", presenter.showRemoveSuccess());
        assertEquals("[!] Gagal menghapus transaksi dengan ID: 5.", presenter.showRemoveFailed(5));
        assertEquals("Berhasil mengubah transaksi.", presenter.showUpdateSuccess());
        assertEquals("[!] Gagal mengubah transaksi dengan ID: 5.", presenter.showUpdateFailed(5));
        assertEquals("[!] ID tidak valid!", presenter.showInvalidId());
        assertEquals("[!] Jumlah harus lebih dari 0", presenter.showValidationError("Jumlah harus lebih dari 0"));
    }

    @Test
    void typeFilterLabelAndAiSaveMessage() {
        assertEquals("Pemasukan", presenter.formatTypeFilter(TransactionTypeFilter.INCOME));
        assertEquals("Semua jenis", presenter.formatTypeFilter(TransactionTypeFilter.ALL));
        assertEquals("Berhasil menambahkan 3 transaksi dari AI.", presenter.showAiSaveSuccess(3));
    }
}
