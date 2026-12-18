import React, { useCallback, useEffect, useState } from 'react';
import {
  Edit3,
  Plus,
  RotateCcw,
  Search,
  Trash2,
  Utensils,
} from 'lucide-react';
import api from '../../api/client';
import { ConfirmModal, Modal } from '../../components/Modal';
import { MenuStatusBadge, VegBadge, formatCurrency } from '../../components/StatusBadges';

const INITIAL_FORM = {
  dishName: '',
  description: '',
  price: '',
  category: 'VEG',
  quantity: '40',
  imageUrl: '',
};

export default function ManageMenuPage() {
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [search, setSearch] = useState('');
  const [categoryFilter, setCategoryFilter] = useState('ALL');
  const [statusFilter, setStatusFilter] = useState('ALL');

  const [formOpen, setFormOpen] = useState(false);
  const [editingItem, setEditingItem] = useState(null);
  const [form, setForm] = useState(INITIAL_FORM);
  const [formError, setFormError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const [removeTarget, setRemoveTarget] = useState(null);
  const [resetOpen, setResetOpen] = useState(false);

  const loadMenu = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const params = {};
      if (categoryFilter !== 'ALL') params.category = categoryFilter;
      if (statusFilter !== 'ALL') params.status = statusFilter;
      if (search.trim()) params.search = search.trim();
      const { data } = await api.get('/admin/menu', { params });
      setItems(data);
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to load daily menu');
    } finally {
      setLoading(false);
    }
  }, [categoryFilter, statusFilter, search]);

  useEffect(() => {
    loadMenu();
  }, [loadMenu]);

  const openAddModal = () => {
    setEditingItem(null);
    setForm(INITIAL_FORM);
    setFormError('');
    setFormOpen(true);
  };

  const openEditModal = (item) => {
    setEditingItem(item);
    setForm({
      dishName: item.dishName || '',
      description: item.description || '',
      price: String(item.price ?? ''),
      category: item.category || 'VEG',
      quantity: String(item.remainingQuantity ?? 0),
      imageUrl: item.imageUrl || '',
    });
    setFormError('');
    setFormOpen(true);
  };

  const handleSaveDish = async (e) => {
    e.preventDefault();
    setFormError('');
    const parsedPrice = Number(form.price);
    const parsedQty = Number(form.quantity);
    if (!form.dishName.trim()) {
      setFormError('Dish name is required.');
      return;
    }
    if (Number.isNaN(parsedPrice) || parsedPrice <= 0) {
      setFormError('Price must be greater than zero.');
      return;
    }
    if (!Number.isInteger(parsedQty) || parsedQty < 0) {
      setFormError('Quantity must be a non-negative whole number.');
      return;
    }

    setSubmitting(true);
    try {
      if (editingItem) {
        await api.put(`/admin/menu/${editingItem.id}`, {
          dishName: form.dishName.trim(),
          description: form.description.trim(),
          price: parsedPrice,
          category: form.category,
          remainingQuantity: parsedQty,
          imageUrl: form.imageUrl.trim(),
        });
      } else {
        await api.post('/admin/menu', {
          dishName: form.dishName.trim(),
          description: form.description.trim(),
          price: parsedPrice,
          category: form.category,
          initialQuantity: parsedQty,
          imageUrl: form.imageUrl.trim(),
        });
      }
      setFormOpen(false);
      await loadMenu();
    } catch (err) {
      setFormError(err.response?.data?.message || 'Failed to save dish');
    } finally {
      setSubmitting(false);
    }
  };

  const handleStatusChange = async (itemId, status) => {
    try {
      await api.patch(`/admin/menu/${itemId}/availability`, { status });
      await loadMenu();
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to update availability');
    }
  };

  const handleConfirmRemove = async () => {
    if (!removeTarget) return;
    setSubmitting(true);
    try {
      await api.delete(`/admin/menu/${removeTarget.id}`);
      setRemoveTarget(null);
      await loadMenu();
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to remove dish');
    } finally {
      setSubmitting(false);
    }
  };

  const handleResetMenu = async () => {
    setSubmitting(true);
    try {
      await api.post('/admin/menu/reset');
      setResetOpen(false);
      await loadMenu();
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to reset daily menu');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Manage Daily Menu</h1>
          <p className="text-sm text-slate-500">
            Items at 0 servings show <strong>Low Quantity</strong> and remain orderable until manually marked <strong>Finished</strong>.
          </p>
        </div>
        <div className="flex flex-wrap items-center gap-2.5">
          <button
            type="button"
            onClick={() => setResetOpen(true)}
            className="inline-flex items-center gap-2 rounded-xl border border-slate-200 bg-white px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
          >
            <RotateCcw className="h-4 w-4" />
            <span>Reset Today’s Menu</span>
          </button>
          <button
            type="button"
            onClick={openAddModal}
            className="inline-flex items-center gap-2 rounded-xl bg-brand-600 px-4 py-2 text-sm font-semibold text-white shadow-sm hover:bg-brand-700"
          >
            <Plus className="h-4 w-4" />
            <span>Add Dish</span>
          </button>
        </div>
      </div>

      {/* Filters */}
      <div className="flex flex-col gap-3 rounded-2xl border border-slate-200 bg-white p-4 shadow-sm sm:flex-row sm:items-center">
        <div className="relative flex-1">
          <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search dish name..."
            className="w-full rounded-xl border border-slate-200 py-2 pl-9 pr-4 text-sm focus:border-brand-500 focus:outline-none"
          />
        </div>

        <select
          value={categoryFilter}
          onChange={(e) => setCategoryFilter(e.target.value)}
          className="rounded-xl border border-slate-200 bg-white px-3.5 py-2 text-sm text-slate-700 focus:border-brand-500 focus:outline-none"
        >
          <option value="ALL">All Food Types</option>
          <option value="VEG">Veg Only</option>
          <option value="NON_VEG">Non-Veg Only</option>
        </select>

        <select
          value={statusFilter}
          onChange={(e) => setStatusFilter(e.target.value)}
          className="rounded-xl border border-slate-200 bg-white px-3.5 py-2 text-sm text-slate-700 focus:border-brand-500 focus:outline-none"
        >
          <option value="ALL">All Statuses</option>
          <option value="AVAILABLE">Available</option>
          <option value="LOW_QUANTITY">Low Quantity</option>
          <option value="FINISHED">Finished</option>
          <option value="REMOVED">Removed</option>
        </select>
      </div>

      {error && (
        <div className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
          {error}
        </div>
      )}

      {/* Menu Grid */}
      {loading ? (
        <div className="grid grid-cols-1 gap-4 md:grid-cols-2 xl:grid-cols-3">
          {Array.from({ length: 6 }).map((_, idx) => (
            <div key={idx} className="h-64 animate-pulse rounded-2xl border border-slate-200 bg-white" />
          ))}
        </div>
      ) : items.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-12 text-center">
          <Utensils className="mx-auto h-10 w-10 text-slate-300" />
          <h3 className="mt-3 text-base font-semibold text-slate-900">No dishes match your filters</h3>
          <p className="mt-1 text-sm text-slate-500">Add a new dish or adjust your search criteria.</p>
        </div>
      ) : (
        <div className="grid grid-cols-1 gap-5 md:grid-cols-2 xl:grid-cols-3">
          {items.map((item) => (
            <div
              key={item.id}
              className={`flex flex-col overflow-hidden rounded-2xl border bg-white shadow-sm transition-all ${
                item.availabilityStatus === 'REMOVED'
                  ? 'border-slate-200 opacity-65'
                  : 'border-slate-200 hover:shadow-md'
              }`}
            >
              <div className="relative h-40 bg-slate-100 flex items-center justify-center overflow-hidden">
                {item.imageUrl ? (
                  <img src={item.imageUrl} alt={item.dishName} className="h-full w-full object-cover" />
                ) : (
                  <Utensils className="h-10 w-10 text-slate-300" />
                )}
                <div className="absolute left-3 top-3 rounded-lg bg-white/95 px-2 py-1 shadow-sm">
                  <VegBadge category={item.category} />
                </div>
                <div className="absolute right-3 top-3">
                  <MenuStatusBadge status={item.availabilityStatus} />
                </div>
              </div>

              <div className="flex flex-1 flex-col p-5">
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <h3 className="text-base font-bold text-slate-900">{item.dishName}</h3>
                    <span className="text-[11px] font-mono text-slate-400">
                      Dish #{item.dishId} · {item.menuDate}
                    </span>
                  </div>
                  <div className="text-base font-bold text-slate-900 tabular-nums">
                    {formatCurrency(item.price)}
                  </div>
                </div>

                <p className="mt-2 line-clamp-2 text-xs text-slate-500 flex-1">
                  {item.description || 'No description provided.'}
                </p>

                <div className="mt-4 flex items-center justify-between rounded-xl bg-slate-50 px-3 py-2 text-xs border border-slate-100">
                  <span className="text-slate-600">Servings Remaining</span>
                  <span
                    className={`font-bold tabular-nums ${
                      item.remainingQuantity === 0
                        ? 'text-amber-600'
                        : item.remainingQuantity <= 5
                        ? 'text-amber-600'
                        : 'text-slate-900'
                    }`}
                  >
                    {item.remainingQuantity} / {item.initialQuantity}
                  </span>
                </div>

                {/* Quick Status Buttons */}
                <div className="mt-3 grid grid-cols-3 gap-1.5 text-xs">
                  {['AVAILABLE', 'LOW_QUANTITY', 'FINISHED'].map((status) => (
                    <button
                      key={status}
                      type="button"
                      onClick={() => handleStatusChange(item.id, status)}
                      className={`rounded-lg border py-1.5 font-medium transition-colors ${
                        item.availabilityStatus === status
                          ? 'border-slate-900 bg-slate-900 text-white'
                          : 'border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
                      }`}
                    >
                      {status === 'AVAILABLE'
                        ? 'Available'
                        : status === 'LOW_QUANTITY'
                        ? 'Low Qty'
                        : 'Finished'}
                    </button>
                  ))}
                </div>

                {/* Edit / Remove */}
                <div className="mt-3 flex items-center gap-2 border-t border-slate-100 pt-3">
                  <button
                    type="button"
                    onClick={() => openEditModal(item)}
                    className="flex flex-1 items-center justify-center gap-1.5 rounded-xl border border-slate-200 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50"
                  >
                    <Edit3 className="h-3.5 w-3.5" />
                    <span>Edit Dish</span>
                  </button>
                  {item.availabilityStatus !== 'REMOVED' && (
                    <button
                      type="button"
                      onClick={() => setRemoveTarget(item)}
                      className="flex items-center justify-center gap-1.5 rounded-xl border border-rose-200 px-3 py-2 text-xs font-semibold text-rose-600 hover:bg-rose-50"
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                      <span>Remove</span>
                    </button>
                  )}
                </div>
              </div>
            </div>
          ))}
        </div>
      )}

      {/* Add / Edit Dish Modal */}
      <Modal
        open={formOpen}
        onClose={() => setFormOpen(false)}
        title={editingItem ? `Edit ${editingItem.dishName}` : 'Add New Dish to Daily Menu'}
        subtitle="Price updates apply to future orders without altering historical order totals."
      >
        {formError && (
          <div className="mb-4 rounded-xl border border-rose-200 bg-rose-50 px-3.5 py-2.5 text-sm text-rose-700">
            {formError}
          </div>
        )}
        <form onSubmit={handleSaveDish} className="space-y-4">
          <div>
            <label className="mb-1 block text-xs font-semibold uppercase text-slate-600">Dish Name *</label>
            <input
              type="text"
              value={form.dishName}
              onChange={(e) => setForm({ ...form, dishName: e.target.value })}
              placeholder="e.g. Masala Dosa"
              className="w-full rounded-xl border border-slate-200 px-3.5 py-2 text-sm focus:border-brand-500 focus:outline-none"
            />
          </div>

          <div>
            <label className="mb-1 block text-xs font-semibold uppercase text-slate-600">Description</label>
            <textarea
              rows={2}
              value={form.description}
              onChange={(e) => setForm({ ...form, description: e.target.value })}
              placeholder="Ingredients, portion details, accompaniments..."
              className="w-full rounded-xl border border-slate-200 px-3.5 py-2 text-sm focus:border-brand-500 focus:outline-none"
            />
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="mb-1 block text-xs font-semibold uppercase text-slate-600">Price (₹) *</label>
              <input
                type="number"
                step="0.01"
                min="1"
                value={form.price}
                onChange={(e) => setForm({ ...form, price: e.target.value })}
                placeholder="60.00"
                className="w-full rounded-xl border border-slate-200 px-3.5 py-2 text-sm focus:border-brand-500 focus:outline-none"
              />
            </div>

            <div>
              <label className="mb-1 block text-xs font-semibold uppercase text-slate-600">
                {editingItem ? 'Remaining Qty *' : 'Initial Qty *'}
              </label>
              <input
                type="number"
                min="0"
                step="1"
                value={form.quantity}
                onChange={(e) => setForm({ ...form, quantity: e.target.value })}
                className="w-full rounded-xl border border-slate-200 px-3.5 py-2 text-sm focus:border-brand-500 focus:outline-none"
              />
            </div>
          </div>

          <div>
            <label className="mb-1 block text-xs font-semibold uppercase text-slate-600">Food Type *</label>
            <div className="grid grid-cols-2 gap-2.5">
              {['VEG', 'NON_VEG'].map((cat) => (
                <button
                  key={cat}
                  type="button"
                  onClick={() => setForm({ ...form, category: cat })}
                  className={`flex items-center justify-center gap-2 rounded-xl border py-2.5 text-sm font-medium ${
                    form.category === cat
                      ? 'border-slate-900 bg-slate-900 text-white'
                      : 'border-slate-200 bg-white text-slate-700 hover:bg-slate-50'
                  }`}
                >
                  <VegBadge category={cat} showLabel={false} />
                  <span>{cat === 'VEG' ? 'Vegetarian' : 'Non-Vegetarian'}</span>
                </button>
              ))}
            </div>
          </div>

          <div>
            <label className="mb-1 block text-xs font-semibold uppercase text-slate-600">Dish Image URL</label>
            <input
              type="url"
              value={form.imageUrl}
              onChange={(e) => setForm({ ...form, imageUrl: e.target.value })}
              placeholder="https://..."
              className="w-full rounded-xl border border-slate-200 px-3.5 py-2 text-sm focus:border-brand-500 focus:outline-none"
            />
          </div>

          <div className="flex justify-end gap-2.5 pt-2">
            <button
              type="button"
              onClick={() => setFormOpen(false)}
              className="rounded-xl border border-slate-200 px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={submitting}
              className="rounded-xl bg-brand-600 px-5 py-2 text-sm font-semibold text-white hover:bg-brand-700 disabled:opacity-50"
            >
              {submitting ? 'Saving...' : editingItem ? 'Save Changes' : 'Add to Daily Menu'}
            </button>
          </div>
        </form>
      </Modal>

      <ConfirmModal
        open={Boolean(removeTarget)}
        onClose={() => setRemoveTarget(null)}
        onConfirm={handleConfirmRemove}
        title="Remove Dish from Today’s Menu"
        message={`Are you sure you want to remove "${removeTarget?.dishName}" from today’s active menu? Existing orders and the permanent dish catalogue remain intact.`}
        confirmLabel="Remove Dish"
        loading={submitting}
      />

      <ConfirmModal
        open={resetOpen}
        onClose={() => setResetOpen(false)}
        onConfirm={handleResetMenu}
        title="Reset Daily Menu"
        message="This resets today’s daily menu availability and servings from the permanent dish catalogue. Old orders, transaction records, and historical menus are preserved."
        confirmLabel="Reset Menu"
        confirmTone="primary"
        loading={submitting}
      />
    </div>
  );
}
