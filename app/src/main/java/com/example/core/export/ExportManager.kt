package com.example.core.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import androidx.room.withTransaction
import com.example.core.database.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ExportResult(
    val file: File,
    val mimeType: String,
    val summary: String
)

data class BackupRestoreSummary(
    val devices: Int,
    val customers: Int,
    val products: Int,
    val sessions: Int,
    val transactions: Int,
    val expenses: Int
)

object ExportManager {

    private fun exportsDir(context: Context): File =
        File(context.cacheDir, "exports").apply { mkdirs() }

    private fun backupsDir(context: Context): File =
        File(context.filesDir, "backups").apply { mkdirs() }

    private fun timestampTag(): String =
        SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())

    suspend fun exportFinancialCsv(
        context: Context,
        transactions: List<TransactionEntity>,
        expenses: List<ExpenseEntity>,
        currency: String
    ): ExportResult = withContext(Dispatchers.IO) {
        val file = File(exportsDir(context), "cyber_arena_report_${timestampTag()}.csv")
        val sb = StringBuilder()
        sb.appendLine("Type,Receipt/Category,Method,Amount($currency),Date,Notes")
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        transactions.forEach { tx ->
            sb.appendLine(
                "\"${tx.transactionType}\",\"${tx.receiptNumber}\",\"${tx.paymentMethod}\",${tx.totalDzd},\"${fmt.format(Date(tx.createdAt))}\",\"${tx.notes.replace("\"", "'")}\""
            )
        }
        expenses.forEach { ex ->
            sb.appendLine(
                "\"EXPENSE\",\"${ex.category}\",\"${ex.paymentMethod}\",-${ex.amountDzd},\"${fmt.format(Date(ex.createdAt))}\",\"${ex.description.replace("\"", "'")}\""
            )
        }
        file.writeText(sb.toString(), Charsets.UTF_8)
        ExportResult(file, "text/csv", "CSV saved: ${file.name}")
    }

    suspend fun exportFinancialPdf(
        context: Context,
        businessName: String,
        currency: String,
        totalRevenue: Double,
        totalExpenses: Double,
        transactions: List<TransactionEntity>,
        sessions: List<SessionEntity>
    ): ExportResult = withContext(Dispatchers.IO) {
        val file = File(exportsDir(context), "cyber_arena_report_${timestampTag()}.pdf")
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.parseColor("#0B0B10")
            textSize = 20f
            isFakeBoldText = true
        }
        val accentPaint = Paint().apply {
            color = Color.parseColor("#FF4655")
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#1E293B")
            textSize = 11f
        }
        val boldPaint = Paint().apply {
            color = Color.parseColor("#0B0B10")
            textSize = 12f
            isFakeBoldText = true
        }

        canvas.drawRect(0f, 0f, 595f, 8f, accentPaint)
        var y = 48f
        canvas.drawText("$businessName — Financial Report", 36f, y, titlePaint)
        y += 20f
        val dateStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE).format(Date())
        canvas.drawText("Generated: $dateStr  |  Mode: Standalone SQLite", 36f, y, bodyPaint)
        y += 30f

        canvas.drawText("Total Revenue: ${String.format(Locale.US, "%.0f", totalRevenue)} $currency", 36f, y, boldPaint)
        y += 18f
        canvas.drawText("Total Expenses: ${String.format(Locale.US, "%.0f", totalExpenses)} $currency", 36f, y, boldPaint)
        y += 18f
        canvas.drawText("Net Profit: ${String.format(Locale.US, "%.0f", totalRevenue - totalExpenses)} $currency", 36f, y, boldPaint)
        y += 18f
        canvas.drawText("Total Sessions Recorded: ${sessions.size}", 36f, y, boldPaint)
        y += 28f

        canvas.drawText("Recent Transactions:", 36f, y, boldPaint)
        y += 18f
        val fmt = SimpleDateFormat("dd/MM HH:mm", Locale.US)
        transactions.take(28).forEach { tx ->
            if (y > 800f) return@forEach
            val line = "${fmt.format(Date(tx.createdAt))}  |  ${tx.receiptNumber}  |  ${tx.transactionType}  |  ${String.format(Locale.US, "%.0f", tx.totalDzd)} $currency"
            canvas.drawText(line, 36f, y, bodyPaint)
            y += 15f
        }

        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        ExportResult(file, "application/pdf", "PDF saved: ${file.name}")
    }

    /**
     * Full operational JSON snapshot backup covering all business tables.
     */
    suspend fun createJsonBackup(context: Context, db: CyberArenaDatabase): ExportResult =
        withContext(Dispatchers.IO) {
            val root = JSONObject()
            root.put("app", "CYBER_ARENA_MOBILE")
            root.put("schemaVersion", 4)
            root.put("createdAt", System.currentTimeMillis())

            val zones = JSONArray()
            db.deviceDao().getZonesOnce().forEach { z ->
                zones.put(JSONObject().apply {
                    put("id", z.id); put("name", z.name); put("description", z.description)
                    put("defaultHourlyRateDzd", z.defaultHourlyRateDzd)
                })
            }
            root.put("zones", zones)

            val devices = JSONArray()
            db.deviceDao().getDevicesOnce().forEach { d ->
                devices.put(JSONObject().apply {
                    put("id", d.id); put("code", d.code); put("name", d.name)
                    put("type", d.type); put("status", d.status); put("zoneId", d.zoneId)
                    put("hourlyRateDzd", d.hourlyRateDzd); put("specs", d.specs); put("createdAt", d.createdAt)
                })
            }
            root.put("devices", devices)

            val customers = JSONArray()
            db.customerDao().getCustomersOnce().forEach { c ->
                customers.put(JSONObject().apply {
                    put("id", c.id); put("customerCode", c.customerCode); put("fullName", c.fullName)
                    put("phone", c.phone); put("notes", c.notes)
                    put("totalSpendingDzd", c.totalSpendingDzd); put("totalSessions", c.totalSessions)
                    put("loyaltyPoints", c.loyaltyPoints); put("debtBalanceDzd", c.debtBalanceDzd)
                    put("registeredAt", c.registeredAt)
                })
            }
            root.put("customers", customers)

            val customerDebts = JSONArray()
            db.customerDao().getDebtsOnce().forEach { cd ->
                customerDebts.put(JSONObject().apply {
                    put("customerId", cd.customerId)
                    put("customerNameSnapshot", cd.customerNameSnapshot)
                    put("entryType", cd.entryType)
                    put("amountDzd", cd.amountDzd)
                    put("paymentMethod", cd.paymentMethod)
                    put("note", cd.note)
                    put("createdByUserId", cd.createdByUserId ?: JSONObject.NULL)
                    put("createdAt", cd.createdAt)
                })
            }
            root.put("customerDebts", customerDebts)

            val categories = JSONArray()
            db.inventoryDao().getCategoriesOnce().forEach { c ->
                categories.put(JSONObject().apply {
                    put("id", c.id); put("name", c.name); put("iconKey", c.iconKey)
                })
            }
            root.put("categories", categories)

            val suppliers = JSONArray()
            db.inventoryDao().getSuppliersOnce().forEach { s ->
                suppliers.put(JSONObject().apply {
                    put("id", s.id); put("name", s.name); put("phone", s.phone); put("notes", s.notes)
                })
            }
            root.put("suppliers", suppliers)

            val products = JSONArray()
            db.inventoryDao().getProductsOnce().forEach { p ->
                products.put(JSONObject().apply {
                    put("id", p.id); put("name", p.name); put("barcode", p.barcode)
                    put("categoryId", p.categoryId); put("supplierId", p.supplierId ?: JSONObject.NULL)
                    put("purchasePriceDzd", p.purchasePriceDzd); put("sellingPriceDzd", p.sellingPriceDzd)
                    put("quantity", p.quantity); put("minStock", p.minStock); put("active", p.active)
                    put("updatedAt", p.updatedAt); put("imageUri", p.imageUri)
                })
            }
            root.put("products", products)

            val invMoves = JSONArray()
            db.inventoryDao().getAllMovementsOnce().forEach { m ->
                invMoves.put(JSONObject().apply {
                    put("productId", m.productId); put("movementType", m.movementType)
                    put("quantityDelta", m.quantityDelta); put("unitCostDzd", m.unitCostDzd)
                    put("resultingQuantity", m.resultingQuantity); put("note", m.note)
                    put("userId", m.userId ?: JSONObject.NULL); put("createdAt", m.createdAt)
                })
            }
            root.put("inventoryMovements", invMoves)

            val sessions = JSONArray()
            db.sessionDao().getSessionsOnce().forEach { s ->
                sessions.put(JSONObject().apply {
                    put("id", s.id); put("deviceId", s.deviceId)
                    put("customerId", s.customerId ?: JSONObject.NULL)
                    put("customerNameSnapshot", s.customerNameSnapshot)
                    put("sessionType", s.sessionType); put("status", s.status)
                    put("hourlyRateDzd", s.hourlyRateDzd); put("startedAtMs", s.startedAtMs)
                    put("endedAtMs", s.endedAtMs ?: JSONObject.NULL)
                    put("pausedAtMs", s.pausedAtMs ?: JSONObject.NULL)
                    put("totalPausedMs", s.totalPausedMs)
                    put("plannedDurationMinutes", s.plannedDurationMinutes ?: JSONObject.NULL)
                    put("prepaidAmountDzd", s.prepaidAmountDzd); put("billedAmountDzd", s.billedAmountDzd)
                    put("isPaid", s.isPaid); put("startedByUserId", s.startedByUserId)
                    put("closedByUserId", s.closedByUserId ?: JSONObject.NULL)
                    put("operationToken", s.operationToken)
                    put("carriedCostDzd", s.carriedCostDzd)
                    put("carriedMinutes", s.carriedMinutes)
                    put("transferCount", s.transferCount)
                })
            }
            root.put("sessions", sessions)

            val sessionOrders = JSONArray()
            db.sessionDao().getAllOrdersOnce().forEach { o ->
                sessionOrders.put(JSONObject().apply {
                    put("sessionId", o.sessionId)
                    put("productId", o.productId ?: JSONObject.NULL)
                    put("itemName", o.itemName)
                    put("quantity", o.quantity)
                    put("unitPriceDzd", o.unitPriceDzd)
                    put("totalDzd", o.totalDzd)
                    put("addedByUserId", o.addedByUserId ?: JSONObject.NULL)
                    put("createdAt", o.createdAt)
                })
            }
            root.put("sessionOrders", sessionOrders)

            val reservations = JSONArray()
            db.reservationDao().getReservationsOnce().forEach { r ->
                reservations.put(JSONObject().apply {
                    put("deviceId", r.deviceId); put("customerId", r.customerId ?: JSONObject.NULL)
                    put("customerNameSnapshot", r.customerNameSnapshot); put("phone", r.phone)
                    put("startAtMs", r.startAtMs); put("durationMinutes", r.durationMinutes)
                    put("endAtMs", r.endAtMs); put("status", r.status); put("notes", r.notes)
                    put("createdByUserId", r.createdByUserId ?: JSONObject.NULL); put("createdAt", r.createdAt)
                })
            }
            root.put("reservations", reservations)

            val transactions = JSONArray()
            db.financeDao().getTransactionsOnce().forEach { tx ->
                transactions.put(JSONObject().apply {
                    put("id", tx.id); put("receiptNumber", tx.receiptNumber)
                    put("transactionType", tx.transactionType); put("paymentMethod", tx.paymentMethod)
                    put("customerId", tx.customerId ?: JSONObject.NULL)
                    put("sessionId", tx.sessionId ?: JSONObject.NULL)
                    put("userId", tx.userId); put("subtotalDzd", tx.subtotalDzd)
                    put("discountDzd", tx.discountDzd); put("totalDzd", tx.totalDzd)
                    put("cashReceivedDzd", tx.cashReceivedDzd); put("changeDueDzd", tx.changeDueDzd)
                    put("notes", tx.notes); put("createdAt", tx.createdAt)
                    put("operationToken", tx.operationToken); put("status", tx.status)
                    put("cancelReason", tx.cancelReason)
                })
            }
            root.put("transactions", transactions)

            val txItems = JSONArray()
            db.financeDao().getAllTransactionItemsOnce().forEach { ti ->
                txItems.put(JSONObject().apply {
                    put("transactionId", ti.transactionId)
                    put("productId", ti.productId ?: JSONObject.NULL)
                    put("itemName", ti.itemName); put("quantity", ti.quantity)
                    put("unitPriceDzd", ti.unitPriceDzd); put("totalDzd", ti.totalDzd)
                })
            }
            root.put("transactionItems", txItems)

            val expenses = JSONArray()
            db.financeDao().getExpensesOnce().forEach { e ->
                expenses.put(JSONObject().apply {
                    put("category", e.category); put("description", e.description)
                    put("amountDzd", e.amountDzd); put("paymentMethod", e.paymentMethod)
                    put("createdByUserId", e.createdByUserId); put("createdAt", e.createdAt)
                })
            }
            root.put("expenses", expenses)

            val registers = JSONArray()
            db.financeDao().getCashRegistersOnce().forEach { r ->
                registers.put(JSONObject().apply {
                    put("id", r.id); put("openingBalanceDzd", r.openingBalanceDzd)
                    put("expectedClosingDzd", r.expectedClosingDzd)
                    put("countedClosingDzd", r.countedClosingDzd ?: JSONObject.NULL)
                    put("discrepancyDzd", r.discrepancyDzd ?: JSONObject.NULL)
                    put("status", r.status); put("openedByUserId", r.openedByUserId)
                    put("closedByUserId", r.closedByUserId ?: JSONObject.NULL)
                    put("openedAt", r.openedAt); put("closedAt", r.closedAt ?: JSONObject.NULL)
                    put("notes", r.notes)
                })
            }
            root.put("cashRegisters", registers)

            val cashMoves = JSONArray()
            db.financeDao().getCashMovementsOnce().forEach { cm ->
                cashMoves.put(JSONObject().apply {
                    put("registerId", cm.registerId); put("movementType", cm.movementType)
                    put("amountDzd", cm.amountDzd); put("description", cm.description)
                    put("referenceId", cm.referenceId ?: JSONObject.NULL)
                    put("userId", cm.userId); put("createdAt", cm.createdAt)
                })
            }
            root.put("cashMovements", cashMoves)

            val maintenance = JSONArray()
            db.opsDao().getMaintenanceOnce().forEach { m ->
                maintenance.put(JSONObject().apply {
                    put("deviceId", m.deviceId); put("title", m.title)
                    put("description", m.description); put("costDzd", m.costDzd)
                    put("status", m.status); put("reportedByUserId", m.reportedByUserId ?: JSONObject.NULL)
                    put("createdAt", m.createdAt); put("resolvedAt", m.resolvedAt ?: JSONObject.NULL)
                })
            }
            root.put("maintenanceRecords", maintenance)

            val file = File(backupsDir(context), "cyber_arena_backup_${timestampTag()}.json")
            file.writeText(root.toString(2), Charsets.UTF_8)
            ExportResult(file, "application/json", "Backup saved: ${file.name}")
        }

    /**
     * Real atomic restoration from a saved JSON backup file.
     * Clears current operational tables and inserts all backed-up records while preserving staff/roles.
     */
    suspend fun restoreFromJsonBackup(
        db: CyberArenaDatabase,
        backupFile: File,
        fallbackUserId: Long
    ): BackupRestoreSummary = withContext(Dispatchers.IO) {
        val raw = backupFile.readText(Charsets.UTF_8)
        val root = JSONObject(raw)
        require(root.optString("app") == "CYBER_ARENA_MOBILE") { "Invalid Cyber Arena backup file" }

        val validUserIds = db.authDao().getUsersOnce().map { it.id }.toSet()
        fun safeUser(id: Long?): Long = if (id != null && id in validUserIds) id else fallbackUserId
        fun safeUserNull(obj: JSONObject, key: String): Long? =
            if (obj.isNull(key)) null else obj.optLong(key).takeIf { it in validUserIds }

        db.withTransaction {
            val sqlDb = db.openHelper.writableDatabase
            // Clear operational tables in FK-safe child-first order
            listOf(
                "transaction_items", "transactions", "session_orders", "session_events", "sessions",
                "reservations", "inventory_movements", "products", "suppliers",
                "categories", "cash_movements", "cash_registers", "expenses",
                "maintenance_records", "notifications", "customer_debts", "devices", "zones", "customers"
            ).forEach { table -> sqlDb.execSQL("DELETE FROM $table") }

            val zoneMap = mutableMapOf<Long, Long>()
            root.optJSONArray("zones")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val newId = db.deviceDao().insertZone(
                        ZoneEntity(
                            name = o.getString("name"),
                            description = o.optString("description"),
                            defaultHourlyRateDzd = o.optDouble("defaultHourlyRateDzd", 200.0)
                        )
                    )
                    zoneMap[o.getLong("id")] = newId
                }
            }

            val deviceMap = mutableMapOf<Long, Long>()
            root.optJSONArray("devices")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val zId = zoneMap[o.optLong("zoneId")] ?: zoneMap.values.firstOrNull()
                        ?: db.deviceDao().insertZone(ZoneEntity(name = "Main Zone"))
                    val newId = db.deviceDao().insertDevice(
                        DeviceEntity(
                            code = o.getString("code"),
                            name = o.getString("name"),
                            type = o.optString("type", "PC"),
                            status = o.optString("status", "AVAILABLE"),
                            zoneId = zId,
                            hourlyRateDzd = o.optDouble("hourlyRateDzd", 200.0),
                            specs = o.optString("specs"),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                    deviceMap[o.getLong("id")] = newId
                }
            }

            val customerMap = mutableMapOf<Long, Long>()
            root.optJSONArray("customers")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val newId = db.customerDao().insertCustomer(
                        CustomerEntity(
                            customerCode = o.getString("customerCode"),
                            fullName = o.getString("fullName"),
                            phone = o.optString("phone"),
                            notes = o.optString("notes"),
                            totalSpendingDzd = o.optDouble("totalSpendingDzd", 0.0),
                            totalSessions = o.optInt("totalSessions", 0),
                            loyaltyPoints = o.optInt("loyaltyPoints", 0),
                            debtBalanceDzd = o.optDouble("debtBalanceDzd", 0.0),
                            registeredAt = o.optLong("registeredAt", System.currentTimeMillis())
                        )
                    )
                    customerMap[o.getLong("id")] = newId
                }
            }

            root.optJSONArray("customerDebts")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val cId = customerMap[o.optLong("customerId")] ?: continue
                    db.customerDao().insertDebt(
                        CustomerDebtEntity(
                            customerId = cId,
                            customerNameSnapshot = o.optString("customerNameSnapshot"),
                            entryType = o.optString("entryType", "DEBT"),
                            amountDzd = o.optDouble("amountDzd", 0.0),
                            paymentMethod = o.optString("paymentMethod", ""),
                            note = o.optString("note", ""),
                            createdByUserId = safeUserNull(o, "createdByUserId"),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            val catMap = mutableMapOf<Long, Long>()
            root.optJSONArray("categories")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val newId = db.inventoryDao().insertCategory(
                        CategoryEntity(name = o.getString("name"), iconKey = o.optString("iconKey", "category"))
                    )
                    catMap[o.getLong("id")] = newId
                }
            }

            val supMap = mutableMapOf<Long, Long>()
            root.optJSONArray("suppliers")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val newId = db.inventoryDao().insertSupplier(
                        SupplierEntity(name = o.getString("name"), phone = o.optString("phone"), notes = o.optString("notes"))
                    )
                    supMap[o.getLong("id")] = newId
                }
            }

            val prodMap = mutableMapOf<Long, Long>()
            root.optJSONArray("products")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val cId = catMap[o.optLong("categoryId")] ?: catMap.values.firstOrNull()
                        ?: db.inventoryDao().insertCategory(CategoryEntity(name = "General"))
                    val sId = if (o.isNull("supplierId")) null else supMap[o.optLong("supplierId")]
                    val newId = db.inventoryDao().insertProduct(
                        ProductEntity(
                            name = o.getString("name"),
                            barcode = o.getString("barcode"),
                            categoryId = cId,
                            supplierId = sId,
                            purchasePriceDzd = o.optDouble("purchasePriceDzd", 0.0),
                            sellingPriceDzd = o.optDouble("sellingPriceDzd", 0.0),
                            quantity = o.optInt("quantity", 0),
                            minStock = o.optInt("minStock", 5),
                            active = o.optBoolean("active", true),
                            updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                            imageUri = o.optString("imageUri", "")
                        )
                    )
                    prodMap[o.getLong("id")] = newId
                }
            }

            root.optJSONArray("inventoryMovements")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val pId = prodMap[o.optLong("productId")] ?: continue
                    db.inventoryDao().insertMovement(
                        InventoryMovementEntity(
                            productId = pId,
                            movementType = o.optString("movementType", "ADJUSTMENT"),
                            quantityDelta = o.optInt("quantityDelta", 0),
                            unitCostDzd = o.optDouble("unitCostDzd", 0.0),
                            resultingQuantity = o.optInt("resultingQuantity", 0),
                            note = o.optString("note"),
                            userId = safeUserNull(o, "userId"),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            val sessionMap = mutableMapOf<Long, Long>()
            root.optJSONArray("sessions")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val dId = deviceMap[o.optLong("deviceId")] ?: continue
                    val oldId = o.optLong("id", -1L)
                    val newId = db.sessionDao().insertSession(
                        SessionEntity(
                            deviceId = dId,
                            customerId = if (o.isNull("customerId")) null else customerMap[o.optLong("customerId")],
                            customerNameSnapshot = o.optString("customerNameSnapshot", "Guest"),
                            sessionType = o.optString("sessionType", "OPEN"),
                            status = o.optString("status", "COMPLETED"),
                            hourlyRateDzd = o.optDouble("hourlyRateDzd", 200.0),
                            startedAtMs = o.optLong("startedAtMs", System.currentTimeMillis()),
                            endedAtMs = if (o.isNull("endedAtMs")) null else o.optLong("endedAtMs"),
                            pausedAtMs = if (o.isNull("pausedAtMs")) null else o.optLong("pausedAtMs"),
                            totalPausedMs = o.optLong("totalPausedMs", 0L),
                            plannedDurationMinutes = if (o.isNull("plannedDurationMinutes")) null else o.optInt("plannedDurationMinutes"),
                            prepaidAmountDzd = o.optDouble("prepaidAmountDzd", 0.0),
                            billedAmountDzd = o.optDouble("billedAmountDzd", 0.0),
                            isPaid = o.optBoolean("isPaid", true),
                            startedByUserId = safeUser(o.optLong("startedByUserId")),
                            closedByUserId = safeUserNull(o, "closedByUserId"),
                            operationToken = o.optString("operationToken", "restored-$i-${System.currentTimeMillis()}"),
                            carriedCostDzd = o.optDouble("carriedCostDzd", 0.0),
                            carriedMinutes = o.optLong("carriedMinutes", 0L),
                            transferCount = o.optInt("transferCount", 0)
                        )
                    )
                    if (oldId > 0) sessionMap[oldId] = newId
                }
            }

            root.optJSONArray("sessionOrders")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val sId = sessionMap[o.optLong("sessionId")] ?: continue
                    db.sessionDao().insertSessionOrder(
                        SessionOrderEntity(
                            sessionId = sId,
                            productId = if (o.isNull("productId")) null else prodMap[o.optLong("productId")],
                            itemName = o.optString("itemName"),
                            quantity = o.optInt("quantity", 1),
                            unitPriceDzd = o.optDouble("unitPriceDzd", 0.0),
                            totalDzd = o.optDouble("totalDzd", 0.0),
                            addedByUserId = safeUserNull(o, "addedByUserId"),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            root.optJSONArray("reservations")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val dId = deviceMap[o.optLong("deviceId")] ?: continue
                    db.reservationDao().insertReservation(
                        ReservationEntity(
                            deviceId = dId,
                            customerId = if (o.isNull("customerId")) null else customerMap[o.optLong("customerId")],
                            customerNameSnapshot = o.optString("customerNameSnapshot", "Guest"),
                            phone = o.optString("phone"),
                            startAtMs = o.optLong("startAtMs"),
                            durationMinutes = o.optInt("durationMinutes", 60),
                            endAtMs = o.optLong("endAtMs"),
                            status = o.optString("status", "CONFIRMED"),
                            notes = o.optString("notes"),
                            createdByUserId = safeUserNull(o, "createdByUserId"),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            val txMap = mutableMapOf<Long, Long>()
            root.optJSONArray("transactions")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val oldId = o.optLong("id", -1L)
                    val newId = db.financeDao().insertTransaction(
                        TransactionEntity(
                            receiptNumber = o.getString("receiptNumber"),
                            transactionType = o.optString("transactionType", "POS_SALE"),
                            paymentMethod = o.optString("paymentMethod", "CASH"),
                            customerId = if (o.isNull("customerId")) null else customerMap[o.optLong("customerId")],
                            sessionId = if (o.isNull("sessionId")) null else sessionMap[o.optLong("sessionId")],
                            userId = safeUser(o.optLong("userId", fallbackUserId)),
                            subtotalDzd = o.optDouble("subtotalDzd", o.optDouble("totalDzd", 0.0)),
                            discountDzd = o.optDouble("discountDzd", 0.0),
                            totalDzd = o.optDouble("totalDzd", 0.0),
                            cashReceivedDzd = o.optDouble("cashReceivedDzd", o.optDouble("totalDzd", 0.0)),
                            changeDueDzd = o.optDouble("changeDueDzd", 0.0),
                            notes = o.optString("notes"),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                            operationToken = o.optString("operationToken", ""),
                            status = o.optString("status", "COMPLETED"),
                            cancelReason = o.optString("cancelReason", "")
                        )
                    )
                    if (oldId > 0) txMap[oldId] = newId
                }
            }

            root.optJSONArray("transactionItems")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val tId = txMap[o.optLong("transactionId")] ?: continue
                    db.financeDao().insertTransactionItem(
                        TransactionItemEntity(
                            transactionId = tId,
                            productId = if (o.isNull("productId")) null else prodMap[o.optLong("productId")],
                            itemName = o.optString("itemName"),
                            quantity = o.optInt("quantity", 1),
                            unitPriceDzd = o.optDouble("unitPriceDzd", 0.0),
                            totalDzd = o.optDouble("totalDzd", 0.0)
                        )
                    )
                }
            }

            var expCount = 0
            root.optJSONArray("expenses")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.financeDao().insertExpense(
                        ExpenseEntity(
                            category = o.optString("category", "General"),
                            description = o.optString("description"),
                            amountDzd = o.optDouble("amountDzd", 0.0),
                            paymentMethod = o.optString("paymentMethod", "CASH"),
                            createdByUserId = safeUser(o.optLong("createdByUserId", fallbackUserId)),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                    expCount++
                }
            }

            val regMap = mutableMapOf<Long, Long>()
            root.optJSONArray("cashRegisters")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val newId = db.financeDao().insertCashRegister(
                        CashRegisterEntity(
                            openingBalanceDzd = o.optDouble("openingBalanceDzd", 0.0),
                            expectedClosingDzd = o.optDouble("expectedClosingDzd", 0.0),
                            countedClosingDzd = if (o.isNull("countedClosingDzd")) null else o.optDouble("countedClosingDzd"),
                            discrepancyDzd = if (o.isNull("discrepancyDzd")) null else o.optDouble("discrepancyDzd"),
                            status = o.optString("status", "CLOSED"),
                            openedByUserId = safeUser(o.optLong("openedByUserId", fallbackUserId)),
                            closedByUserId = safeUserNull(o, "closedByUserId"),
                            openedAt = o.optLong("openedAt", System.currentTimeMillis()),
                            closedAt = if (o.isNull("closedAt")) null else o.optLong("closedAt"),
                            notes = o.optString("notes")
                        )
                    )
                    regMap[o.optLong("id")] = newId
                }
            }

            root.optJSONArray("cashMovements")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val rId = regMap[o.optLong("registerId")] ?: continue
                    db.financeDao().insertCashMovement(
                        CashMovementEntity(
                            registerId = rId,
                            movementType = o.optString("movementType", "OPENING"),
                            amountDzd = o.optDouble("amountDzd", 0.0),
                            description = o.optString("description"),
                            referenceId = if (o.isNull("referenceId")) null else o.optLong("referenceId"),
                            userId = safeUser(o.optLong("userId", fallbackUserId)),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            root.optJSONArray("maintenanceRecords")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val dId = deviceMap[o.optLong("deviceId")] ?: continue
                    db.opsDao().insertMaintenance(
                        MaintenanceRecordEntity(
                            deviceId = dId,
                            title = o.optString("title"),
                            description = o.optString("description"),
                            costDzd = o.optDouble("costDzd", 0.0),
                            status = o.optString("status", "OPEN"),
                            reportedByUserId = safeUserNull(o, "reportedByUserId"),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                            resolvedAt = if (o.isNull("resolvedAt")) null else o.optLong("resolvedAt")
                        )
                    )
                }
            }

            db.opsDao().upsertSetting(SettingEntity("initialized_once", "true"))

            BackupRestoreSummary(
                devices = deviceMap.size,
                customers = customerMap.size,
                products = prodMap.size,
                sessions = sessionMap.size,
                transactions = txMap.size,
                expenses = expCount
            )
        }
    }

    fun listBackupFiles(context: Context): List<File> =
        backupsDir(context)
            .listFiles { f -> f.extension == "json" }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()

    /**
     * Creates a daily automatic snapshot (cyber_arena_auto_yyyyMMdd.json) and keeps
     * only the 7 most recent auto-backups to protect device storage.
     */
    suspend fun createAutoDailyBackup(context: Context, db: CyberArenaDatabase, dayKey: String): ExportResult =
        withContext(Dispatchers.IO) {
            val baseResult = createJsonBackup(context, db)
            val autoFile = File(backupsDir(context), "cyber_arena_auto_$dayKey.json")
            if (autoFile.exists()) autoFile.delete()
            baseResult.file.copyTo(autoFile, overwrite = true)
            baseResult.file.delete()
            val autoFiles = backupsDir(context)
                .listFiles { f -> f.name.startsWith("cyber_arena_auto_") && f.extension == "json" }
                ?.sortedByDescending { it.lastModified() }
                ?: emptyList()
            autoFiles.drop(7).forEach { it.delete() }
            ExportResult(autoFile, "application/json", "Auto backup saved: ${autoFile.name}")
        }

    fun getLatestBackupFile(context: Context): File? = listBackupFiles(context).firstOrNull()

    fun shareFile(context: Context, result: ExportResult) {
        val authority = "${context.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, result.file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = result.mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share ${result.file.name}"))
    }
}
