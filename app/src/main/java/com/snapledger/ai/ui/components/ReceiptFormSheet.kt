package com.snapledger.ai.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.snapledger.ai.data.local.ExpenseCategory
import com.snapledger.ai.data.local.ReceiptEntity
import com.snapledger.ai.scanner.ParsedReceipt
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptEditorSheet(
    currency: String,
    initialParsed: ParsedReceipt? = null,
    existingReceipt: ReceiptEntity? = null,
    onDismiss: () -> Unit,
    onSave: (
        merchant: String,
        amount: Double,
        taxAmount: Double,
        category: ExpenseCategory,
        isTaxDeductible: Boolean,
        deductionRate: Double,
        paymentMethod: String,
        notes: String
    ) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var merchant by remember {
        mutableStateOf(existingReceipt?.merchant ?: initialParsed?.merchant ?: "")
    }
    var amountText by remember {
        mutableStateOf(
            when {
                existingReceipt != null -> "%.2f".format(Locale.US, existingReceipt.amount)
                initialParsed != null && initialParsed.amount > 0 -> "%.2f".format(Locale.US, initialParsed.amount)
                else -> ""
            }
        )
    }
    var taxText by remember {
        mutableStateOf(
            when {
                existingReceipt != null -> "%.2f".format(Locale.US, existingReceipt.taxAmount)
                initialParsed != null && initialParsed.taxAmount > 0 -> "%.2f".format(Locale.US, initialParsed.taxAmount)
                else -> ""
            }
        )
    }
    var category by remember {
        mutableStateOf(existingReceipt?.categoryEnum ?: initialParsed?.category ?: ExpenseCategory.OFFICE)
    }
    var deductible by remember {
        mutableStateOf(existingReceipt?.isTaxDeductible ?: initialParsed?.isTaxDeductible ?: true)
    }
    var deductionRate by remember {
        mutableDoubleStateOf(existingReceipt?.deductionRate ?: initialParsed?.deductionRate ?: 1.0)
    }
    var paymentMethod by remember {
        mutableStateOf(existingReceipt?.paymentMethod ?: initialParsed?.paymentMethod ?: "Business Card")
    }
    var notes by remember {
        mutableStateOf(existingReceipt?.notes ?: initialParsed?.notes ?: "")
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = when {
                    existingReceipt != null -> "Edit Receipt"
                    initialParsed != null -> "Review AI Extraction (${(initialParsed.confidenceScore * 100).toInt()}%)"
                    else -> "Add Manual Expense"
                },
                style = MaterialTheme.typography.headlineMedium
            )

            OutlinedTextField(
                value = merchant,
                onValueChange = { merchant = it },
                label = { Text("Merchant / Vendor") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Total ($currency)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = taxText,
                    onValueChange = { taxText = it },
                    label = { Text("Tax ($currency)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Text("Category", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExpenseCategory.entries.forEach { entry ->
                    FilterChip(
                        selected = category == entry,
                        onClick = {
                            category = entry
                            deductible = entry.defaultDeductible
                            deductionRate = entry.defaultDeductionRate
                        },
                        label = { Text(entry.displayName) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Tax Deductible Write-Off", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = if (deductible) "${(deductionRate * 100).toInt()}% deductible" else "Personal expense",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = deductible, onCheckedChange = { deductible = it })
            }

            if (deductible) {
                Slider(
                    value = deductionRate.toFloat(),
                    onValueChange = { deductionRate = it.toDouble() },
                    valueRange = 0.25f..1f,
                    steps = 2
                )
            }

            OutlinedTextField(
                value = paymentMethod,
                onValueChange = { paymentMethod = it },
                label = { Text("Payment Method") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Tax Notes / Client") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(6.dp))

            Button(
                onClick = {
                    val amount = amountText.replace(",", "").toDoubleOrNull() ?: 0.0
                    val tax = taxText.replace(",", "").toDoubleOrNull() ?: 0.0
                    onSave(merchant, amount, tax, category, deductible, deductionRate, paymentMethod, notes)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (existingReceipt != null) "Save Changes" else "Save to Tax Ledger")
            }

            if (onDelete != null) {
                OutlinedButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Delete Receipt", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
