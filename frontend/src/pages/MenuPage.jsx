import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Minus, Plus, Search, ShoppingBag, SlidersHorizontal } from 'lucide-react';
import { studentApi } from '../api/client';
import { useCart } from '../context/CartContext';
import { AvailabilityBadge, VegBadge } from '../components/VegBadge';
import PollSection from '../components/PollSection';

export default function MenuPage() {
  const { items: cartItems, addItem, updateQuantity, itemCount, totalAmount } = useCart();
  const [dishes, setDishes] = useState([]);
  const [polls, setPolls] = useState([]);
  const [category, setCategory] = useState('ALL');
  const [search, setSearch] = useState('');
  const [sort, setSort] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadMenuAndPolls = useCallback(async () => {
    try {
      const [menuData, pollData] = await Promise.all([
        studentApi.getMenu({ category, search, sort }),
        studentApi.getActivePolls(),
      ]);
      setDishes(menuData);
      setPolls(pollData);
      setError('');
    } catch (err) {
      setError(err.message || 'Failed to load menu');
    } finally {
      setLoading(false);
    }
  }, [category, search, sort]);

  useEffect(() => {
    const timer = setTimeout(loadMenuAndPolls, 150);
    return () => clearTimeout(timer);
  }, [loadMenuAndPolls]);

  const getCartQty = (dishId) => cartItems.find((i) => i.dishId === dishId)?.quantity || 0;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Canteen Menu</h1>
          <p className="text-sm text-slate-500">
            Freshly prepared dishes — pre-order now and pick up in your slot
          </p>
        </div>

        {itemCount > 0 && (
          <Link
            to="/checkout"
            className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-orange-600 hover:bg-orange-700 text-white text-sm font-semibold shadow-sm transition-colors"
          >
            <ShoppingBag className="w-4 h-4" />
            Checkout ({itemCount}) · ₹{totalAmount.toFixed(2)}
          </Link>
        )}
      </div>

      {/* Filters & Search */}
      <div className="bg-white rounded-2xl border border-slate-200 shadow-sm p-4 flex flex-col md:flex-row items-stretch md:items-center justify-between gap-3">
        <div className="flex items-center gap-2 flex-wrap">
          {[
            { key: 'ALL', label: 'All Items' },
            { key: 'VEG', label: 'Vegetarian' },
            { key: 'NON_VEG', label: 'Non-Vegetarian' },
          ].map((tab) => (
            <button
              key={tab.key}
              type="button"
              onClick={() => setCategory(tab.key)}
              className={`px-3.5 py-2 rounded-xl text-sm font-semibold transition-colors cursor-pointer ${
                category === tab.key
                  ? 'bg-slate-900 text-white'
                  : 'bg-slate-100 text-slate-600 hover:bg-slate-200'
              }`}
            >
              {tab.label}
            </button>
          ))}
        </div>

        <div className="flex flex-col sm:flex-row items-stretch sm:items-center gap-3">
          <div className="relative">
            <Search className="w-4 h-4 text-slate-400 absolute left-3 top-3" />
            <input
              type="text"
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="Search dishes..."
              className="w-full sm:w-60 pl-9 pr-3 py-2 rounded-xl border border-slate-200 text-sm focus:outline-none focus:ring-2 focus:ring-orange-500"
            />
          </div>

          <div className="relative flex items-center">
            <SlidersHorizontal className="w-4 h-4 text-slate-400 absolute left-3 pointer-events-none" />
            <select
              value={sort}
              onChange={(e) => setSort(e.target.value)}
              className="pl-9 pr-8 py-2 rounded-xl border border-slate-200 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-orange-500"
            >
              <option value="">Sort: Default</option>
              <option value="price_asc">Price: Low to High</option>
              <option value="price_desc">Price: High to Low</option>
            </select>
          </div>
        </div>
      </div>

      {error && (
        <div className="rounded-xl bg-rose-50 border border-rose-200 px-4 py-3 text-sm text-rose-700">
          {error}
        </div>
      )}

      {/* Dish Grid */}
      {loading ? (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
          {[1, 2, 3, 4, 5, 6].map((n) => (
            <div key={n} className="h-80 bg-white rounded-2xl border border-slate-200 animate-pulse" />
          ))}
        </div>
      ) : dishes.length === 0 ? (
        <div className="bg-white rounded-2xl border border-slate-200 p-12 text-center">
          <p className="text-slate-600 font-medium">No dishes matched your filter.</p>
        </div>
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
          {dishes.map((dish) => {
            const isFinished = dish.availability === 'FINISHED';
            const qty = getCartQty(dish.id);

            return (
              <article
                key={dish.id}
                className={`bg-white rounded-2xl border border-slate-200 shadow-sm overflow-hidden flex flex-col transition-all ${
                  isFinished ? 'opacity-75' : 'hover:shadow-md'
                }`}
              >
                <div className="relative h-44 bg-slate-100">
                  {dish.imageUrl ? (
                    <img
                      src={dish.imageUrl}
                      alt={dish.name}
                      className={`w-full h-full object-cover ${isFinished ? 'grayscale' : ''}`}
                    />
                  ) : (
                    <div className="w-full h-full flex items-center justify-center text-slate-400 text-sm">
                      No Image
                    </div>
                  )}
                  <div className="absolute top-3 left-3 bg-white/95 backdrop-blur p-1 rounded-lg shadow-sm">
                    <VegBadge category={dish.category} />
                  </div>
                  <div className="absolute top-3 right-3">
                    <AvailabilityBadge
                      availability={dish.availability}
                      remainingQuantity={dish.remainingQuantity}
                    />
                  </div>
                </div>

                <div className="p-5 flex-1 flex flex-col justify-between gap-4">
                  <div>
                    <div className="flex items-start justify-between gap-2">
                      <h3 className="font-bold text-slate-900 text-lg leading-snug">
                        {dish.name}
                      </h3>
                      <span className="font-extrabold text-slate-900 text-lg shrink-0">
                        ₹{Number(dish.price).toFixed(2)}
                      </span>
                    </div>
                    {dish.description && (
                      <p className="text-sm text-slate-500 mt-1.5 line-clamp-2">
                        {dish.description}
                      </p>
                    )}
                    {dish.availability === 'LOW_QUANTITY' && (
                      <p className="text-xs font-medium text-amber-700 mt-2">
                        Limited servings left — still available to order!
                      </p>
                    )}
                  </div>

                  {isFinished ? (
                    <button
                      type="button"
                      disabled
                      className="w-full py-2.5 rounded-xl bg-slate-100 text-slate-400 text-sm font-semibold cursor-not-allowed"
                    >
                      Finished for Today
                    </button>
                  ) : qty > 0 ? (
                    <div className="flex items-center justify-between bg-orange-50 border border-orange-200 rounded-xl p-1.5">
                      <button
                        type="button"
                        onClick={() => updateQuantity(dish.id, -1)}
                        className="w-9 h-9 rounded-lg bg-white text-slate-700 hover:bg-orange-100 flex items-center justify-center shadow-sm cursor-pointer"
                      >
                        <Minus className="w-4 h-4" />
                      </button>
                      <span className="font-bold text-orange-900 text-sm">
                        {qty} in Cart
                      </span>
                      <button
                        type="button"
                        onClick={() => updateQuantity(dish.id, 1)}
                        className="w-9 h-9 rounded-lg bg-orange-600 text-white hover:bg-orange-700 flex items-center justify-center shadow-sm cursor-pointer"
                      >
                        <Plus className="w-4 h-4" />
                      </button>
                    </div>
                  ) : (
                    <button
                      type="button"
                      onClick={() => addItem(dish)}
                      className="w-full py-2.5 rounded-xl bg-slate-900 hover:bg-orange-600 text-white text-sm font-semibold transition-colors cursor-pointer"
                    >
                      Add to Cart
                    </button>
                  )}
                </div>
              </article>
            );
          })}
        </div>
      )}

      {/* Student-Side Dish Voting Section */}
      <PollSection
        polls={polls}
        onPollUpdated={(updated) =>
          setPolls((prev) => prev.map((p) => (p.id === updated.id ? updated : p)))
        }
      />
    </div>
  );
}
