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
    if (dish.availability === 'FINISHED' || dish.availability === 'REMOVED') return;
    setItems((prev) => {
      const existing = prev.find((i) => i.dishId === dish.id);
      if (existing) {
        return prev.map((i) =>
          i.dishId === dish.id
            ? {
                ...i,
                dishName: dish.name,
                unitPrice: Number(dish.price),
                availability: dish.availability,
                quantity: i.quantity + 1,
                subtotal: Number(dish.price) * (i.quantity + 1),
              }
            : i
        );
      }
      return [
        ...prev,
        {
          dishId: dish.id,
          dishName: dish.name,
          unitPrice: Number(dish.price),
          imageUrl: dish.imageUrl,
          category: dish.category,
          availability: dish.availability,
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

  const syncWithBackend = useCallback(async () => {
    if (items.length === 0) {
      setValidationWarnings([]);
      setValidForCheckout(true);
      return { validForCheckout: false, items: [], errors: [] };
    }
    const res = await studentApi.validateCart(
      items.map((i) => ({ dishId: i.dishId, quantity: i.quantity }))
    );
    setItems((prev) =>
      res.items.map((serverItem) => {
        const local = prev.find((p) => p.dishId === serverItem.dishId);
        return {
          dishId: serverItem.dishId,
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
