import { createContext, useContext, useEffect, useState } from 'react';

const CartContext = createContext(null);
const CART_STORAGE_KEY = 'grabngo_cart';

const INITIAL_CART = {
  items: [],
  selectedSlotId: null,
  orderAgainMeta: null
};

/**
 * Shared Cart Context used across Module A (Order Again) and Module B/C (Menu, Cart & Checkout).
 * Never reuses old order IDs, payment transaction IDs, or previous time slots.
 */
export function CartProvider({ children }) {
  const [cart, setCart] = useState(() => {
    const raw = localStorage.getItem(CART_STORAGE_KEY);
    if (!raw) return INITIAL_CART;
    try {
      return { ...INITIAL_CART, ...JSON.parse(raw) };
    } catch {
      return INITIAL_CART;
    }
  });

  useEffect(() => {
    localStorage.setItem(CART_STORAGE_KEY, JSON.stringify(cart));
  }, [cart]);

  const loadFromOrderAgain = (orderAgainResponse) => {
    const mappedItems = (orderAgainResponse.orderableItems || []).map((item) => ({
      menuItemId: item.menuItemId,
      name: item.dishName,
      category: item.category,
      price: Number(item.currentPrice),
      quantity: item.quantity,
      imageUrl: item.imageUrl || null
    }));

    setCart({
      items: mappedItems,
      selectedSlotId: null, // Force student to choose a new available time slot
      orderAgainMeta: {
        sourceOrderNumber: orderAgainResponse.sourceOrderNumber,
        unavailableItems: orderAgainResponse.unavailableItems || [],
        note: orderAgainResponse.note
      }
    });
  };

  const setSelectedSlotId = (slotId) => {
    setCart((prev) => ({ ...prev, selectedSlotId: slotId }));
  };

  const updateItemQuantity = (menuItemId, delta) => {
    setCart((prev) => ({
      ...prev,
      items: prev.items
        .map((item) =>
          item.menuItemId === menuItemId
            ? { ...item, quantity: item.quantity + delta }
            : item
        )
        .filter((item) => item.quantity > 0)
    }));
  };

  const clearCart = () => {
    setCart(INITIAL_CART);
  };

  const itemCount = cart.items.reduce((sum, item) => sum + item.quantity, 0);
  const cartTotal = cart.items.reduce((sum, item) => sum + item.price * item.quantity, 0);

  return (
    <CartContext.Provider
      value={{
        items: cart.items,
        selectedSlotId: cart.selectedSlotId,
        orderAgainMeta: cart.orderAgainMeta,
        itemCount,
        cartTotal,
        loadFromOrderAgain,
        setSelectedSlotId,
        updateItemQuantity,
        clearCart
      }}
    >
      {children}
    </CartContext.Provider>
  );
}

export function useCart() {
  const ctx = useContext(CartContext);
  if (!ctx) {
    throw new Error('useCart must be used within CartProvider');
  }
  return ctx;
}
