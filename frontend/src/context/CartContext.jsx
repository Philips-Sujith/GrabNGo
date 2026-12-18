import { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { studentApi } from '../api/client';

const CartContext = createContext(null);
const CART_KEY = 'grabngo_cart';

export function CartProvider({ children }) {
  const [items, setItems] = useState(() => {
    try {
      const saved = localStorage.getItem(CART_KEY);
      return saved ? JSON.parse(saved) : [];
    } catch {
      return [];
    }
  });
  const [validationWarnings, setValidationWarnings] = useState([]);
  const [validForCheckout, setValidForCheckout] = useState(true);

  useEffect(() => {
    localStorage.setItem(CART_KEY, JSON.stringify(items));
  }, [items]);

  const addItem = useCallback((dish) => {
    const status = dish.availability || dish.availabilityStatus;
    if (status === 'FINISHED' || status === 'REMOVED') return;
    const dishId = dish.dishId || dish.id;
    const dailyMenuItemId = dish.dailyMenuItemId || null;
    const dishName = dish.name || dish.dishName;

    setItems((prev) => {
      const existing = prev.find((i) => i.dishId === dishId);
      if (existing) {
        return prev.map((i) =>
          i.dishId === dishId
            ? {
                ...i,
                dailyMenuItemId: dailyMenuItemId ?? i.dailyMenuItemId,
                dishName,
                unitPrice: Number(dish.price),
                availability: status,
                quantity: i.quantity + 1,
                subtotal: Number(dish.price) * (i.quantity + 1),
              }
            : i
        );
      }
      return [
        ...prev,
        {
          dishId,
          dailyMenuItemId,
          dishName,
          unitPrice: Number(dish.price),
          imageUrl: dish.imageUrl,
          category: dish.category,
          availability: status,
          quantity: 1,
          subtotal: Number(dish.price),
        },
      ];
    });
  }, []);

  const updateQuantity = useCallback((dishId, delta) => {
    setItems((prev) =>
      prev
        .map((i) => {
          if (i.dishId !== dishId) return i;
          const nextQty = i.quantity + delta;
          if (nextQty <= 0) return null;
          return {
            ...i,
            quantity: nextQty,
            subtotal: Number(i.unitPrice) * nextQty,
          };
        })
        .filter(Boolean)
    );
  }, []);

  const removeItem = useCallback((dishId) => {
    setItems((prev) => prev.filter((i) => i.dishId !== dishId));
  }, []);

  const clearCart = useCallback(() => {
    setItems([]);
    setValidationWarnings([]);
    setValidForCheckout(true);
  }, []);

  const loadFromOrderAgain = useCallback((orderAgainPayload) => {
    const nextItems = (orderAgainPayload?.orderableItems || []).map((item) => ({
      dishId: item.dishId,
      dailyMenuItemId: item.dailyMenuItemId,
      dishName: item.dishName,
      unitPrice: Number(item.currentPrice),
      imageUrl: item.imageUrl,
      category: item.category,
      availability: item.availability,
      warning: item.reason,
      quantity: item.quantity,
      subtotal: Number(item.subtotal),
    }));
    setItems(nextItems);
    setValidationWarnings([]);
    setValidForCheckout(nextItems.length > 0);
  }, []);

  const syncWithBackend = useCallback(async () => {
    if (items.length === 0) {
      setValidationWarnings([]);
      setValidForCheckout(true);
      return { validForCheckout: false, items: [], errors: [] };
    }
    const res = await studentApi.validateCart(
      items.map((i) => ({
        dishId: i.dishId,
        dailyMenuItemId: i.dailyMenuItemId || null,
        quantity: i.quantity,
      }))
    );
    setItems((prev) =>
      res.items.map((serverItem) => {
        const local = prev.find((p) => p.dishId === serverItem.dishId);
        return {
          dishId: serverItem.dishId,
          dailyMenuItemId: serverItem.dailyMenuItemId ?? local?.dailyMenuItemId,
          dishName: serverItem.dishName,
          unitPrice: Number(serverItem.currentPrice),
          imageUrl: local?.imageUrl,
          category: local?.category,
          availability: serverItem.availability,
          purchasable: serverItem.purchasable,
          warning: serverItem.warning,
          quantity: serverItem.quantity,
          subtotal: Number(serverItem.subtotal),
        };
      })
    );
    setValidationWarnings(res.errors || []);
    setValidForCheckout(res.validForCheckout);
    return res;
  }, [items]);

  const itemCount = items.reduce((sum, i) => sum + i.quantity, 0);
  const totalAmount = items.reduce((sum, i) => sum + Number(i.unitPrice) * i.quantity, 0);

  return (
    <CartContext.Provider
      value={{
        items,
        itemCount,
        totalAmount,
        validationWarnings,
        validForCheckout,
        addItem,
        updateQuantity,
        removeItem,
        clearCart,
        loadFromOrderAgain,
        syncWithBackend,
      }}
    >
      {children}
    </CartContext.Provider>
  );
}

export function useCart() {
  const ctx = useContext(CartContext);
  if (!ctx) throw new Error('useCart must be used inside CartProvider');
  return ctx;
}
